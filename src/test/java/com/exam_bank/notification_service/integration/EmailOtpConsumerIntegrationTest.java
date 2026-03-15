package com.exam_bank.notification_service.integration;

import com.exam_bank.notification_service.dto.EmailOtpMessage;
import com.exam_bank.notification_service.dto.AccountLockedMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;

@SpringBootTest(properties = {
        "auth.notification.listener.auto-startup=true",
        "spring.mail.host=localhost",
        "spring.mail.port=2525"
})
@Testcontainers(disabledWithoutDocker = true)
class EmailOtpConsumerIntegrationTest {

    @Container
    static final RabbitMQContainer rabbitMQContainer = new RabbitMQContainer("rabbitmq:3.13-management-alpine");

    @DynamicPropertySource
    static void registerRabbitProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", rabbitMQContainer::getHost);
        registry.add("spring.rabbitmq.port", rabbitMQContainer::getAmqpPort);
        registry.add("spring.rabbitmq.username", rabbitMQContainer::getAdminUsername);
        registry.add("spring.rabbitmq.password", rabbitMQContainer::getAdminPassword);
    }

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @Value("${auth.notification.exchange}")
    private String exchange;

    @Value("${auth.notification.email-otp-routing-key}")
    private String routingKey;

    @Value("${auth.notification.email-account-locked-routing-key}")
    private String accountLockedRoutingKey;

    @Value("${auth.notification.email-queue}")
    private String emailQueue;

    @Value("${auth.notification.email-account-locked-queue}")
    private String accountLockedQueue;

    @Value("${auth.notification.email-dead-letter-queue}")
    private String deadLetterQueue;

    @Value("${auth.notification.email-account-locked-dead-letter-queue}")
    private String accountLockedDeadLetterQueue;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @BeforeEach
    void clearQueuesAndMocks() {
        rabbitAdmin.purgeQueue(emailQueue, true);
        rabbitAdmin.purgeQueue(accountLockedQueue, true);
        rabbitAdmin.purgeQueue(deadLetterQueue, true);
        rabbitAdmin.purgeQueue(accountLockedDeadLetterQueue, true);
        reset(javaMailSender);
    }

    @Test
    void shouldConsumeMessageAndSendOtpEmail() {
        EmailOtpMessage payload = new EmailOtpMessage("user@gmail.com", "123456");

        rabbitTemplate.convertAndSend(exchange, routingKey, payload);

        await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> verify(javaMailSender, atLeastOnce()).send(any(SimpleMailMessage.class)));

        var mailCaptor = forClass(SimpleMailMessage.class);
        verify(javaMailSender, atLeastOnce()).send(mailCaptor.capture());
        SimpleMailMessage lastEmail = mailCaptor.getValue();
        assertThat(lastEmail.getTo()).containsExactly("user@gmail.com");
        assertThat(lastEmail.getText()).contains("123456");
    }

    @Test
    void shouldDeadLetterMessageWhenPayloadInvalid() {
        Map<String, Object> invalidPayload = Map.of("email", "user@gmail.com");

        rabbitTemplate.convertAndSend(exchange, routingKey, invalidPayload);

        await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    Message deadLetter = rabbitTemplate.receive(deadLetterQueue);
                    assertThat(deadLetter).isNotNull();
                });
    }

    @Test
    void shouldConsumeAccountLockedMessageAndSendEmail() {
        AccountLockedMessage payload = new AccountLockedMessage(
                "user@gmail.com",
                "User One",
                "Violate policy",
                "admin@example.com",
                "2026-03-15T10:00:00Z");

        rabbitTemplate.convertAndSend(exchange, accountLockedRoutingKey, payload);

        await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> verify(javaMailSender, atLeastOnce()).send(any(SimpleMailMessage.class)));

        var mailCaptor = forClass(SimpleMailMessage.class);
        verify(javaMailSender, atLeastOnce()).send(mailCaptor.capture());
        SimpleMailMessage lastEmail = mailCaptor.getValue();
        assertThat(lastEmail.getTo()).containsExactly("user@gmail.com");
        assertThat(lastEmail.getText()).contains("Violate policy");
        assertThat(lastEmail.getText()).contains("admin@example.com");
    }

    @Test
    void shouldDeadLetterAccountLockedMessageWhenPayloadInvalid() {
        Map<String, Object> invalidPayload = Map.of("email", "user@gmail.com");

        rabbitTemplate.convertAndSend(exchange, accountLockedRoutingKey, invalidPayload);

        await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    Message deadLetter = rabbitTemplate.receive(accountLockedDeadLetterQueue);
                    assertThat(deadLetter).isNotNull();
                });
    }
}

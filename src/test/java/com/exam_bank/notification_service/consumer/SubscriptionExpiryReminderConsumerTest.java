package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.SubscriptionExpiryReminderMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.mail.MailSendException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("SubscriptionExpiryReminderConsumer Unit Tests")
class SubscriptionExpiryReminderConsumerTest {

    @Mock
    private EmailOtpMailService emailOtpMailService;

    @InjectMocks
    private SubscriptionExpiryReminderConsumer consumer;

    @Test
    @DisplayName("consumeSubscriptionExpiryReminder rejects invalid payload")
    void consumeSubscriptionExpiryReminderRejectsInvalidPayload() {
        SubscriptionExpiryReminderMessage message = new SubscriptionExpiryReminderMessage();
        message.setSubscriptionId(1L);
        message.setUserEmail("member@example.com");
        message.setExpiresAt(" ");

        assertThatThrownBy(() -> consumer.consumeSubscriptionExpiryReminder(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid subscription-expiry-reminder payload");
    }

    @Test
    @DisplayName("consumeSubscriptionExpiryReminder forwards message to mail service")
    void consumeSubscriptionExpiryReminderForwardsToMailService() {
        SubscriptionExpiryReminderMessage message = new SubscriptionExpiryReminderMessage();
        message.setSubscriptionId(25L);
        message.setSubscriberUserId(100L);
        message.setUserEmail("member@example.com");
        message.setUserFullName("Member A");
        message.setPlanName("Pro Plan");
        message.setPurchasedPrice(BigDecimal.valueOf(149000));
        message.setExpiresAt("2026-04-13T09:00:00Z");
        message.setRemindedAt("2026-04-10T09:00:00Z");

        consumer.consumeSubscriptionExpiryReminder(message);

        verify(emailOtpMailService).sendSubscriptionExpiryReminderEmail(
                "member@example.com",
                "Member A",
                25L,
                "Pro Plan",
                BigDecimal.valueOf(149000),
                "2026-04-13T09:00:00Z",
                "2026-04-10T09:00:00Z");
    }

    @Test
    @DisplayName("consumeSubscriptionExpiryReminder wraps MailSendException")
    void consumeSubscriptionExpiryReminderWrapsMailSendException() {
        SubscriptionExpiryReminderMessage message = new SubscriptionExpiryReminderMessage();
        message.setSubscriptionId(25L);
        message.setUserEmail("member@example.com");
        message.setExpiresAt("2026-04-13T09:00:00Z");

        doThrow(new MailSendException("SMTP timeout"))
                .when(emailOtpMailService)
                .sendSubscriptionExpiryReminderEmail(
                        "member@example.com",
                        null,
                        25L,
                        null,
                        null,
                        "2026-04-13T09:00:00Z",
                        null);

        assertThatThrownBy(() -> consumer.consumeSubscriptionExpiryReminder(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("SMTP send failed, routed to DLQ")
                .hasCauseInstanceOf(MailSendException.class);
    }
}

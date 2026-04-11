package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_contract.dto.SubscriptionReviewedMessage;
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
@DisplayName("SubscriptionReviewedConsumer Unit Tests")
class SubscriptionReviewedConsumerTest {

    @Mock
    private EmailOtpMailService emailOtpMailService;

    @InjectMocks
    private SubscriptionReviewedConsumer consumer;

    @Test
    @DisplayName("consumeSubscriptionReviewed rejects invalid payload")
    void consumeSubscriptionReviewedRejectsInvalidPayload() {
        SubscriptionReviewedMessage message = new SubscriptionReviewedMessage();
        message.setSubscriptionId(1L);
        message.setDecision("APPROVED");
        message.setUserEmail(" ");

        assertThatThrownBy(() -> consumer.consumeSubscriptionReviewed(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid subscription-reviewed payload");
    }

    @Test
    @DisplayName("consumeSubscriptionReviewed forwards message to mail service")
    void consumeSubscriptionReviewedForwardsToMailService() {
        SubscriptionReviewedMessage message = new SubscriptionReviewedMessage();
        message.setSubscriptionId(25L);
        message.setSubscriberUserId(100L);
        message.setUserEmail("member@example.com");
        message.setUserFullName("Member A");
        message.setPlanName("Pro Plan");
        message.setPurchasedPrice(BigDecimal.valueOf(149000));
        message.setDecision("APPROVED");
        message.setReviewedBy("admin01");
        message.setReviewNote("Looks valid");
        message.setReviewedAt("2026-04-10T09:00:00Z");

        consumer.consumeSubscriptionReviewed(message);

        verify(emailOtpMailService).sendSubscriptionReviewedEmail(
                "member@example.com",
                "Member A",
                25L,
                "Pro Plan",
                BigDecimal.valueOf(149000),
                "APPROVED",
                "admin01",
                "Looks valid",
                "2026-04-10T09:00:00Z");
    }

    @Test
    @DisplayName("consumeSubscriptionReviewed wraps MailSendException")
    void consumeSubscriptionReviewedWrapsMailSendException() {
        SubscriptionReviewedMessage message = new SubscriptionReviewedMessage();
        message.setSubscriptionId(25L);
        message.setUserEmail("member@example.com");
        message.setDecision("REJECTED");

        doThrow(new MailSendException("SMTP timeout"))
                .when(emailOtpMailService)
                .sendSubscriptionReviewedEmail(
                        "member@example.com",
                        null,
                        25L,
                        null,
                        null,
                        "REJECTED",
                        null,
                        null,
                        null);

        assertThatThrownBy(() -> consumer.consumeSubscriptionReviewed(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("SMTP send failed, routed to DLQ")
                .hasCauseInstanceOf(MailSendException.class);
    }
}


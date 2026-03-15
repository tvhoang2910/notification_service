package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.AccountLockedMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.mail.MailSendException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AccountLockedConsumerTest {

    private final EmailOtpMailService emailOtpMailService = mock(EmailOtpMailService.class);
    private final AccountLockedConsumer consumer = new AccountLockedConsumer(emailOtpMailService);

    @Test
    void shouldSendEmailWhenValidMessageReceived() {
        AccountLockedMessage message = new AccountLockedMessage(
                "user@gmail.com",
                "User One",
                "Violate policy",
                "admin@example.com",
                "2026-03-15T10:00:00Z");

        consumer.consumeAccountLocked(message);

        verify(emailOtpMailService).sendAccountLockedEmail(
                "user@gmail.com",
                "User One",
                "Violate policy",
                "admin@example.com",
                "2026-03-15T10:00:00Z");
    }

    @Test
    void shouldThrowWhenMessageMissingEmail() {
        AccountLockedMessage message = new AccountLockedMessage("", "User One", "Violate policy", "admin@example.com",
                null);

        assertThatThrownBy(() -> consumer.consumeAccountLocked(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid account-locked message payload");
    }

    @Test
    void shouldThrowWhenMessageMissingReason() {
        AccountLockedMessage message = new AccountLockedMessage("user@gmail.com", "User One", "", "admin@example.com",
                null);

        assertThatThrownBy(() -> consumer.consumeAccountLocked(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid account-locked message payload");
    }

    @Test
    void shouldThrowNoRequeueWhenMailSendFails() {
        AccountLockedMessage message = new AccountLockedMessage(
                "user@gmail.com",
                "User One",
                "Violate policy",
                "admin@example.com",
                "2026-03-15T10:00:00Z");
        doThrow(new MailSendException("smtp unavailable"))
                .when(emailOtpMailService)
                .sendAccountLockedEmail("user@gmail.com", "User One", "Violate policy", "admin@example.com",
                        "2026-03-15T10:00:00Z");

        assertThatThrownBy(() -> consumer.consumeAccountLocked(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("SMTP send failed, routed to DLQ");
    }
}

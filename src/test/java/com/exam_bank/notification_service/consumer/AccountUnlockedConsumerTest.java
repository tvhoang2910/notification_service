package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.AccountUnlockedMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.mail.MailSendException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AccountUnlockedConsumerTest {

    private final EmailOtpMailService emailOtpMailService = mock(EmailOtpMailService.class);
    private final AccountUnlockedConsumer consumer = new AccountUnlockedConsumer(emailOtpMailService);

    @Test
    void shouldSendEmailWhenValidMessageReceived() {
        AccountUnlockedMessage message = new AccountUnlockedMessage(
                "user@gmail.com",
                "User One",
                "Appeal approved",
                "admin@example.com",
                "2026-03-15T10:00:00Z");

        consumer.consumeAccountUnlocked(message);

        verify(emailOtpMailService).sendAccountUnlockedEmail(
                "user@gmail.com",
                "User One",
                "Appeal approved",
                "admin@example.com",
                "2026-03-15T10:00:00Z");
    }

    @Test
    void shouldThrowWhenMessageMissingEmail() {
        AccountUnlockedMessage message = new AccountUnlockedMessage("", "User One", "Appeal approved",
                "admin@example.com", null);

        assertThatThrownBy(() -> consumer.consumeAccountUnlocked(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid account-unlocked message payload");
    }

    @Test
    void shouldThrowWhenMessageMissingReason() {
        AccountUnlockedMessage message = new AccountUnlockedMessage("user@gmail.com", "User One", "",
                "admin@example.com", null);

        assertThatThrownBy(() -> consumer.consumeAccountUnlocked(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid account-unlocked message payload");
    }

    @Test
    void shouldThrowNoRequeueWhenMailSendFails() {
        AccountUnlockedMessage message = new AccountUnlockedMessage(
                "user@gmail.com",
                "User One",
                "Appeal approved",
                "admin@example.com",
                "2026-03-15T10:00:00Z");
        doThrow(new MailSendException("smtp unavailable"))
                .when(emailOtpMailService)
                .sendAccountUnlockedEmail("user@gmail.com", "User One", "Appeal approved", "admin@example.com",
                        "2026-03-15T10:00:00Z");

        assertThatThrownBy(() -> consumer.consumeAccountUnlocked(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("SMTP send failed, routed to DLQ");
    }
}

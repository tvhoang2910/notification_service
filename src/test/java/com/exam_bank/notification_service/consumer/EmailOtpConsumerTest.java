package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.EmailOtpMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.mail.MailSendException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

class EmailOtpConsumerTest {

    private final EmailOtpMailService emailOtpMailService = mock(EmailOtpMailService.class);
    private final EmailOtpConsumer consumer = new EmailOtpConsumer(emailOtpMailService);

    @Test
    void shouldSendEmailWhenValidMessageReceived() {
        EmailOtpMessage message = new EmailOtpMessage("user@gmail.com", "123456", "EMAIL_VERIFICATION");

        consumer.consumeEmailOtp(message);

        verify(emailOtpMailService).sendOtpEmail("user@gmail.com", "123456", "EMAIL_VERIFICATION");
    }

    @Test
    void shouldUseForgotPasswordPurposeWhenPurposeMissing() {
        EmailOtpMessage message = new EmailOtpMessage("user@gmail.com", "123456");

        consumer.consumeEmailOtp(message);

        verify(emailOtpMailService).sendOtpEmail("user@gmail.com", "123456", "FORGOT_PASSWORD");
    }

    @Test
    void shouldThrowWhenMessageMissingEmail() {
        EmailOtpMessage message = new EmailOtpMessage("", "123456");

        assertThatThrownBy(() -> consumer.consumeEmailOtp(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid OTP message payload");
    }

    @Test
    void shouldThrowWhenMessageMissingOtp() {
        EmailOtpMessage message = new EmailOtpMessage("user@gmail.com", "");

        assertThatThrownBy(() -> consumer.consumeEmailOtp(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid OTP message payload");
    }

    @Test
    void shouldThrowNoRequeueWhenMailSendFails() {
        EmailOtpMessage message = new EmailOtpMessage("user@gmail.com", "123456");
        doThrow(new MailSendException("smtp unavailable"))
                .when(emailOtpMailService)
                .sendOtpEmail("user@gmail.com", "123456", "FORGOT_PASSWORD");

        assertThatThrownBy(() -> consumer.consumeEmailOtp(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("SMTP send failed, routed to DLQ");
    }
}

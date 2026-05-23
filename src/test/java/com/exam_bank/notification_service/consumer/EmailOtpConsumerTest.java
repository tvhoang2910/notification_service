package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.EmailOtpMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.mail.MailSendException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmailOtpConsumer Unit Tests")
class EmailOtpConsumerTest {

    @Mock
    private EmailOtpMailService emailOtpMailService;

    @InjectMocks
    private EmailOtpConsumer consumer;

    @Test
    @DisplayName("consumeEmailOtp rejects null payload")
    void consumeEmailOtpRejectsNullPayload() {
        assertThatThrownBy(() -> consumer.consumeEmailOtp(null))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid OTP message payload");
    }

    @Test
    @DisplayName("consumeEmailOtp rejects payload with blank email or otp")
    void consumeEmailOtpRejectsBlankFields() {
        EmailOtpMessage missingEmail = new EmailOtpMessage();
        missingEmail.setEmail("  ");
        missingEmail.setOtp("123456");

        EmailOtpMessage missingOtp = new EmailOtpMessage();
        missingOtp.setEmail("user@example.com");
        missingOtp.setOtp("  ");

        assertThatThrownBy(() -> consumer.consumeEmailOtp(missingEmail))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid OTP message payload");

        assertThatThrownBy(() -> consumer.consumeEmailOtp(missingOtp))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("Invalid OTP message payload");
    }

    @Test
    @DisplayName("consumeEmailOtp uses FORGOT_PASSWORD when purpose is blank")
    void consumeEmailOtpUsesDefaultPurposeWhenBlank() {
        EmailOtpMessage message = new EmailOtpMessage();
        message.setEmail("user@example.com");
        message.setOtp("880011");
        message.setPurpose("   ");

        consumer.consumeEmailOtp(message);

        verify(emailOtpMailService).sendOtpEmail("user@example.com", "880011", "FORGOT_PASSWORD");
    }

    @Test
    @DisplayName("consumeEmailOtp forwards temporary password purpose")
    void consumeEmailOtpForwardsTemporaryPasswordPurpose() {
        EmailOtpMessage message = new EmailOtpMessage("user@example.com", "TempPass-123", "TEMP_PASSWORD");

        consumer.consumeEmailOtp(message);

        verify(emailOtpMailService).sendOtpEmail("user@example.com", "TempPass-123", "TEMP_PASSWORD");
    }

    @Test
    @DisplayName("consumeEmailOtp wraps SMTP exception with no-requeue AMQP exception")
    void consumeEmailOtpWrapsSmtpException() {
        EmailOtpMessage message = new EmailOtpMessage("user@example.com", "445566", "EMAIL_VERIFICATION");
        doThrow(new MailSendException("SMTP unavailable"))
                .when(emailOtpMailService)
                .sendOtpEmail("user@example.com", "445566", "EMAIL_VERIFICATION");

        assertThatThrownBy(() -> consumer.consumeEmailOtp(message))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessage("SMTP send failed, routed to DLQ")
                .hasCauseInstanceOf(MailSendException.class);
    }
}

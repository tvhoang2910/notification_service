package com.exam_bank.notification_service.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmailOtpMailService Unit Tests")
class EmailOtpMailServiceTest {

    @Mock
    private JavaMailSender javaMailSender;

    @Test
    @DisplayName("sendOtpEmail uses temporary password template")
    void sendOtpEmailUsesTemporaryPasswordTemplate() {
        EmailOtpMailService service = new EmailOtpMailService(javaMailSender, "");

        service.sendOtpEmail("user@example.com", "TempPass-123", "TEMP_PASSWORD");

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender).send(messageCaptor.capture());

        SimpleMailMessage message = messageCaptor.getValue();
        assertThat(message.getTo()).containsExactly("user@example.com");
        assertThat(message.getSubject()).contains("temporary password");
        assertThat(message.getText()).contains("TempPass-123");
        assertThat(message.getText()).contains("change your password immediately");
    }
}
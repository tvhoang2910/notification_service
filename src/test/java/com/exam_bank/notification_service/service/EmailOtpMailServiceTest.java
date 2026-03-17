package com.exam_bank.notification_service.service;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

class EmailOtpMailServiceTest {

    @Test
    void shouldBuildAndSendOtpEmailWithConfiguredFrom() {
        JavaMailSender javaMailSender = mock(JavaMailSender.class);
        EmailOtpMailService service = new EmailOtpMailService(javaMailSender, "noreply@example.com");

        service.sendOtpEmail("user@gmail.com", "123456", "FORGOT_PASSWORD");

        var messageCaptor = forClass(SimpleMailMessage.class);
        verify(javaMailSender, times(1)).send(messageCaptor.capture());

        SimpleMailMessage sent = messageCaptor.getValue();
        assertThat(sent.getTo()).containsExactly("user@gmail.com");
        assertThat(sent.getFrom()).isEqualTo("noreply@example.com");
        assertThat(sent.getSubject()).isEqualTo("Your OTP Verification Code");
        assertThat(sent.getText()).contains("123456");
    }

    @Test
    void shouldBuildAndSendVerifyEmailOtpTemplate() {
        JavaMailSender javaMailSender = mock(JavaMailSender.class);
        EmailOtpMailService service = new EmailOtpMailService(javaMailSender, "noreply@example.com");

        service.sendOtpEmail("user@gmail.com", "123456", "EMAIL_VERIFICATION");

        var messageCaptor = forClass(SimpleMailMessage.class);
        verify(javaMailSender, times(1)).send(messageCaptor.capture());

        SimpleMailMessage sent = messageCaptor.getValue();
        assertThat(sent.getSubject()).isEqualTo("ExamBank email verification code");
        assertThat(sent.getText()).contains("activate sign-in");
    }

    @Test
    void shouldBuildAndSendAccountLockedEmailWithReason() throws Exception {
        JavaMailSender javaMailSender = mock(JavaMailSender.class);
        EmailOtpMailService service = new EmailOtpMailService(javaMailSender, "noreply@example.com");
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        service.sendAccountLockedEmail(
                "user@gmail.com",
                "User One",
                "Violate policy",
                "admin@example.com",
                "2026-03-15T10:00:00Z");

        verify(javaMailSender, times(1)).send(mimeMessage);
        assertThat(mimeMessage.getAllRecipients()[0].toString()).isEqualTo("user@gmail.com");
        assertThat(mimeMessage.getFrom()[0].toString()).contains("noreply@example.com");
        assertThat(mimeMessage.getSubject()).isEqualTo("Thong bao khoa tai khoan ExamBank");

        String decodedContent = extractTextContent(mimeMessage.getContent());
        assertThat(decodedContent).contains("Violate policy");
        assertThat(decodedContent).contains("admin@example.com");
    }

    @Test
    void shouldBuildAndSendAccountUnlockedEmailWithReason() throws Exception {
        JavaMailSender javaMailSender = mock(JavaMailSender.class);
        EmailOtpMailService service = new EmailOtpMailService(javaMailSender, "noreply@example.com");
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        service.sendAccountUnlockedEmail(
                "user@gmail.com",
                "User One",
                "Appeal approved",
                "admin@example.com",
                "2026-03-15T10:00:00Z");

        verify(javaMailSender, times(1)).send(mimeMessage);
        assertThat(mimeMessage.getAllRecipients()[0].toString()).isEqualTo("user@gmail.com");
        assertThat(mimeMessage.getFrom()[0].toString()).contains("noreply@example.com");
        assertThat(mimeMessage.getSubject()).isEqualTo("Thong bao mo khoa tai khoan ExamBank");

        String decodedContent = extractTextContent(mimeMessage.getContent());
        assertThat(decodedContent).contains("Appeal approved");
        assertThat(decodedContent).contains("admin@example.com");
    }

    private String extractTextContent(Object content) throws Exception {
        if (content instanceof String text) {
            return text;
        }
        if (content instanceof Multipart multipart) {
            StringBuilder builder = new StringBuilder();
            for (int index = 0; index < multipart.getCount(); index++) {
                builder.append(extractTextContent(multipart.getBodyPart(index).getContent()));
            }
            return builder.toString();
        }
        return content != null ? content.toString() : "";
    }
}

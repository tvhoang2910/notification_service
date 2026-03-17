package com.exam_bank.notification_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailOtpMailService {

    private static final String DEFAULT_REASON = "No reason provided";
    private static final String DEFAULT_CHANGED_BY = "system";
    private static final String DEFAULT_CHANGED_AT = "unknown-time";
    private static final String PURPOSE_EMAIL_VERIFICATION = "EMAIL_VERIFICATION";

    private static final Logger log = LoggerFactory.getLogger(EmailOtpMailService.class);

    private final JavaMailSender javaMailSender;
    private final String fromAddress;

    public EmailOtpMailService(
            JavaMailSender javaMailSender,
            @Value("${notification.email.from:}") String fromAddress) {
        this.javaMailSender = javaMailSender;
        this.fromAddress = fromAddress;
    }

    public void sendOtpEmail(String toEmail, String otp, String purpose) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        if (PURPOSE_EMAIL_VERIFICATION.equalsIgnoreCase(purpose)) {
            message.setSubject("ExamBank email verification code");
            message.setText("Your email verification OTP is: " + otp
                    + "\nPlease verify your account to activate sign-in.");
        } else {
            message.setSubject("Your OTP Verification Code");
            message.setText("Your OTP is: " + otp + "\nDo not share this code with anyone.");
        }

        if (StringUtils.hasText(fromAddress)) {
            message.setFrom(fromAddress);
        }

        javaMailSender.send(message);
        log.info("Sending OTP email to {}, purpose: {}", toEmail, purpose);
    }

    public void sendAccountLockedEmail(String toEmail, String fullName, String reason, String changedBy,
            String changedAt) {
        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(toEmail);
            helper.setSubject("Thong bao khoa tai khoan ExamBank");
            helper.setText(buildAccountLockedHtml(fullName, reason, changedBy, changedAt), true);
            if (StringUtils.hasText(fromAddress)) {
                helper.setFrom(fromAddress);
            }

            javaMailSender.send(mimeMessage);
            log.info("Sending account-locked HTML email to {}", toEmail);
        } catch (MessagingException exception) {
            log.warn("Failed to build HTML account-locked email for {}, fallback to text", toEmail, exception);
            sendAccountLockedEmailFallback(toEmail, fullName, reason, changedBy, changedAt);
        }
    }

    public void sendAccountUnlockedEmail(String toEmail, String fullName, String reason, String changedBy,
            String changedAt) {
        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(toEmail);
            helper.setSubject("Thong bao mo khoa tai khoan ExamBank");
            helper.setText(buildAccountUnlockedHtml(fullName, reason, changedBy, changedAt), true);
            if (StringUtils.hasText(fromAddress)) {
                helper.setFrom(fromAddress);
            }

            javaMailSender.send(mimeMessage);
            log.info("Sending account-unlocked HTML email to {}", toEmail);
        } catch (MessagingException exception) {
            log.warn("Failed to build HTML account-unlocked email for {}, fallback to text", toEmail, exception);
            sendAccountUnlockedEmailFallback(toEmail, fullName, reason, changedBy, changedAt);
        }
    }

    private void sendAccountLockedEmailFallback(String toEmail, String fullName, String reason, String changedBy,
            String changedAt) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Thong bao khoa tai khoan ExamBank");
        message.setText(buildAccountLockedBody(fullName, reason, changedBy, changedAt));

        if (StringUtils.hasText(fromAddress)) {
            message.setFrom(fromAddress);
        }

        javaMailSender.send(message);
        log.info("Sending account-locked text email to {}", toEmail);
    }

    private void sendAccountUnlockedEmailFallback(String toEmail, String fullName, String reason, String changedBy,
            String changedAt) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Thong bao mo khoa tai khoan ExamBank");
        message.setText(buildAccountUnlockedBody(fullName, reason, changedBy, changedAt));

        if (StringUtils.hasText(fromAddress)) {
            message.setFrom(fromAddress);
        }

        javaMailSender.send(message);
        log.info("Sending account-unlocked text email to {}", toEmail);
    }

    private String buildAccountLockedBody(String fullName, String reason, String changedBy, String changedAt) {
        String safeName = StringUtils.hasText(fullName) ? fullName : "User";
        String safeReason = StringUtils.hasText(reason) ? reason : DEFAULT_REASON;
        String safeChangedBy = StringUtils.hasText(changedBy) ? changedBy : DEFAULT_CHANGED_BY;
        String safeChangedAt = StringUtils.hasText(changedAt) ? changedAt : DEFAULT_CHANGED_AT;

        return "Hello " + safeName + ",\n\n"
                + "Your account has been locked by an administrator.\n"
                + "Reason: " + safeReason + "\n"
                + "Changed by: " + safeChangedBy + "\n"
                + "Changed at: " + safeChangedAt + "\n\n"
                + "If you think this is a mistake, please contact support.";
    }

    private String buildAccountLockedHtml(String fullName, String reason, String changedBy, String changedAt) {
        String safeName = StringUtils.hasText(fullName) ? escapeHtml(fullName) : "User";
        String safeReason = StringUtils.hasText(reason) ? escapeHtml(reason) : DEFAULT_REASON;
        String safeChangedBy = StringUtils.hasText(changedBy) ? escapeHtml(changedBy) : DEFAULT_CHANGED_BY;
        String safeChangedAt = StringUtils.hasText(changedAt) ? escapeHtml(changedAt) : DEFAULT_CHANGED_AT;

        return "<html><body style='margin:0;padding:0;background:#f8fafc;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;'>"
                + "<table role='presentation' width='100%' cellspacing='0' cellpadding='0' style='padding:24px 0;'>"
                + "<tr><td align='center'>"
                + "<table role='presentation' width='640' cellspacing='0' cellpadding='0' style='background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;overflow:hidden;'>"
                + "<tr><td style='padding:18px 24px;background:linear-gradient(120deg,#0f172a,#1e293b);color:#ffffff;'>"
                + "<div style='font-size:20px;font-weight:700;letter-spacing:0.3px;'>ExamBank</div>"
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Thong bao he thong tai khoan</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#b91c1c;'>Tai khoan cua ban da bi khoa</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Xin chao <strong>" + safeName
                + "</strong>, tai khoan cua ban da bi khoa boi quan tri vien.</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:#fef2f2;border:1px solid #fecaca;border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Ly do:</strong> " + safeReason + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Nguoi thao tac:</strong> " + safeChangedBy
                + "</div>"
                + "<div style='font-size:13px;'><strong>Thoi diem:</strong> " + safeChangedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Neu ban can ho tro hoac cho rang day la nham lan, vui long lien he bo phan van hanh.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tu dong tu ExamBank Notification Service.</td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    private String buildAccountUnlockedBody(String fullName, String reason, String changedBy, String changedAt) {
        String safeName = StringUtils.hasText(fullName) ? fullName : "User";
        String safeReason = StringUtils.hasText(reason) ? reason : DEFAULT_REASON;
        String safeChangedBy = StringUtils.hasText(changedBy) ? changedBy : DEFAULT_CHANGED_BY;
        String safeChangedAt = StringUtils.hasText(changedAt) ? changedAt : DEFAULT_CHANGED_AT;

        return "Hello " + safeName + ",\n\n"
                + "Your account has been unlocked by an administrator.\n"
                + "Reason: " + safeReason + "\n"
                + "Changed by: " + safeChangedBy + "\n"
                + "Changed at: " + safeChangedAt + "\n\n"
                + "You can now sign in to ExamBank again.";
    }

    private String buildAccountUnlockedHtml(String fullName, String reason, String changedBy, String changedAt) {
        String safeName = StringUtils.hasText(fullName) ? escapeHtml(fullName) : "User";
        String safeReason = StringUtils.hasText(reason) ? escapeHtml(reason) : DEFAULT_REASON;
        String safeChangedBy = StringUtils.hasText(changedBy) ? escapeHtml(changedBy) : DEFAULT_CHANGED_BY;
        String safeChangedAt = StringUtils.hasText(changedAt) ? escapeHtml(changedAt) : DEFAULT_CHANGED_AT;

        return "<html><body style='margin:0;padding:0;background:#f8fafc;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;'>"
                + "<table role='presentation' width='100%' cellspacing='0' cellpadding='0' style='padding:24px 0;'>"
                + "<tr><td align='center'>"
                + "<table role='presentation' width='640' cellspacing='0' cellpadding='0' style='background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;overflow:hidden;'>"
                + "<tr><td style='padding:18px 24px;background:linear-gradient(120deg,#0f172a,#1e293b);color:#ffffff;'>"
                + "<div style='font-size:20px;font-weight:700;letter-spacing:0.3px;'>ExamBank</div>"
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Thong bao he thong tai khoan</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#15803d;'>Tai khoan cua ban da duoc mo khoa</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Xin chao <strong>" + safeName
                + "</strong>, tai khoan cua ban da duoc mo khoa boi quan tri vien.</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:#f0fdf4;border:1px solid #bbf7d0;border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Ly do:</strong> " + safeReason + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Nguoi thao tac:</strong> " + safeChangedBy
                + "</div>"
                + "<div style='font-size:13px;'><strong>Thoi diem:</strong> " + safeChangedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Ban co the dang nhap lai vao ExamBank ngay bay gio.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tu dong tu ExamBank Notification Service.</td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}

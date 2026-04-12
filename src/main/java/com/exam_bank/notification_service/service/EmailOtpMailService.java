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

import java.math.BigDecimal;

@Service
public class EmailOtpMailService {

    private static final String DEFAULT_REASON = "No reason provided";
    private static final String DEFAULT_CHANGED_BY = "system";
    private static final String DEFAULT_CHANGED_AT = "unknown-time";
    private static final String PURPOSE_EMAIL_VERIFICATION = "EMAIL_VERIFICATION";
    private static final String DECISION_APPROVED = "APPROVED";
    private static final String DECISION_REJECTED = "REJECTED";
    private static final String DECISION_CANCELLED = "CANCELLED";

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

    public void sendSubscriptionReviewRequestedEmail(
            String reviewerEmail,
            String reviewerFullName,
            Long subscriptionId,
            String userFullName,
            String userEmail,
            String planName,
            BigDecimal purchasedPrice,
            String transactionRef,
            String billImageUrl,
            String submittedAt) {
        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(reviewerEmail);
            helper.setSubject("ExamBank - Co yeu cau can duyet thanh toan Premium");
            helper.setText(buildSubscriptionReviewRequestedHtml(
                    reviewerFullName,
                    subscriptionId,
                    userFullName,
                    userEmail,
                    planName,
                    purchasedPrice,
                    transactionRef,
                    billImageUrl,
                    submittedAt), true);
            if (StringUtils.hasText(fromAddress)) {
                helper.setFrom(fromAddress);
            }

            javaMailSender.send(mimeMessage);
            log.info("Sending subscription-review-requested HTML email to {}", reviewerEmail);
        } catch (MessagingException exception) {
            log.warn("Failed to build HTML subscription-review-requested email for {}, fallback to text", reviewerEmail,
                    exception);
            sendSubscriptionReviewRequestedEmailFallback(
                    reviewerEmail,
                    reviewerFullName,
                    subscriptionId,
                    userFullName,
                    userEmail,
                    planName,
                    purchasedPrice,
                    transactionRef,
                    billImageUrl,
                    submittedAt);
        }
    }

    private void sendSubscriptionReviewRequestedEmailFallback(
            String reviewerEmail,
            String reviewerFullName,
            Long subscriptionId,
            String userFullName,
            String userEmail,
            String planName,
            BigDecimal purchasedPrice,
            String transactionRef,
            String billImageUrl,
            String submittedAt) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(reviewerEmail);
        message.setSubject("ExamBank - Co yeu cau can duyet thanh toan Premium");

        String safeReviewerName = StringUtils.hasText(reviewerFullName) ? reviewerFullName : "Reviewer";
        String safeUserName = StringUtils.hasText(userFullName) ? userFullName : "Unknown user";
        String safeUserEmail = StringUtils.hasText(userEmail) ? userEmail : "unknown@email";
        String safePlanName = StringUtils.hasText(planName) ? planName : "Unknown plan";
        String safePrice = purchasedPrice == null ? "N/A" : purchasedPrice.toPlainString();
        String safeTransactionRef = StringUtils.hasText(transactionRef) ? transactionRef : "-";
        String safeBillImageUrl = StringUtils.hasText(billImageUrl) ? billImageUrl : "-";
        String safeSubmittedAt = StringUtils.hasText(submittedAt) ? submittedAt : DEFAULT_CHANGED_AT;

        message.setText("Hello " + safeReviewerName + ",\n\n"
                + "Co yeu cau thanh toan Premium can duyet.\n"
                + "Subscription ID: " + subscriptionId + "\n"
                + "Nguoi gui: " + safeUserName + " (" + safeUserEmail + ")\n"
                + "Goi: " + safePlanName + "\n"
                + "So tien: " + safePrice + "\n"
                + "Ma giao dich: " + safeTransactionRef + "\n"
                + "Bill: " + safeBillImageUrl + "\n"
                + "Thoi diem gui: " + safeSubmittedAt + "\n\n"
                + "Vui long truy cap trang duyet thanh toan de xu ly.");

        if (StringUtils.hasText(fromAddress)) {
            message.setFrom(fromAddress);
        }

        javaMailSender.send(message);
        log.info("Sending subscription-review-requested text email to {}", reviewerEmail);
    }

    private String buildSubscriptionReviewRequestedHtml(
            String reviewerFullName,
            Long subscriptionId,
            String userFullName,
            String userEmail,
            String planName,
            BigDecimal purchasedPrice,
            String transactionRef,
            String billImageUrl,
            String submittedAt) {
        String safeReviewerName = StringUtils.hasText(reviewerFullName) ? escapeHtml(reviewerFullName) : "Reviewer";
        String safeUserName = StringUtils.hasText(userFullName) ? escapeHtml(userFullName) : "Unknown user";
        String safeUserEmail = StringUtils.hasText(userEmail) ? escapeHtml(userEmail) : "unknown@email";
        String safePlanName = StringUtils.hasText(planName) ? escapeHtml(planName) : "Unknown plan";
        String safePrice = purchasedPrice == null ? "N/A" : escapeHtml(purchasedPrice.toPlainString());
        String safeTransactionRef = StringUtils.hasText(transactionRef) ? escapeHtml(transactionRef) : "-";
        String safeBillImageUrl = StringUtils.hasText(billImageUrl) ? escapeHtml(billImageUrl) : "-";
        String safeSubmittedAt = StringUtils.hasText(submittedAt) ? escapeHtml(submittedAt) : DEFAULT_CHANGED_AT;
        String safeSubscriptionId = subscriptionId == null ? "-" : String.valueOf(subscriptionId);

        return "<html><body style='margin:0;padding:0;background:#f8fafc;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;'>"
                + "<table role='presentation' width='100%' cellspacing='0' cellpadding='0' style='padding:24px 0;'>"
                + "<tr><td align='center'>"
                + "<table role='presentation' width='640' cellspacing='0' cellpadding='0' style='background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;overflow:hidden;'>"
                + "<tr><td style='padding:18px 24px;background:linear-gradient(120deg,#0f172a,#1e293b);color:#ffffff;'>"
                + "<div style='font-size:20px;font-weight:700;letter-spacing:0.3px;'>ExamBank</div>"
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Thong bao duyet thanh toan Premium</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#0369a1;'>Co request can duyet</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Xin chao <strong>" + safeReviewerName
                + "</strong>, he thong vua ghi nhan mot yeu cau thanh toan can ban kiem tra.</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:#f0f9ff;border:1px solid #bae6fd;border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Subscription ID:</strong> "
                + safeSubscriptionId + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Nguoi gui:</strong> " + safeUserName + " ("
                + safeUserEmail + ")</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Goi:</strong> " + safePlanName + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>So tien:</strong> " + safePrice + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Ma giao dich:</strong> " + safeTransactionRef
                + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Bill:</strong> " + safeBillImageUrl + "</div>"
                + "<div style='font-size:13px;'><strong>Thoi diem gui:</strong> " + safeSubmittedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Vui long truy cap trang duyet thanh toan de xu ly request nay.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tu dong tu ExamBank Notification Service.</td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    public void sendSubscriptionReviewedEmail(
            String userEmail,
            String userFullName,
            Long subscriptionId,
            String planName,
            BigDecimal purchasedPrice,
            String decision,
            String reviewedBy,
            String reviewNote,
            String reviewedAt) {
        String subject = resolveReviewedSubject(decision);

        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(userEmail);
            helper.setSubject(subject);
            helper.setText(buildSubscriptionReviewedHtml(
                    userFullName,
                    subscriptionId,
                    planName,
                    purchasedPrice,
                    decision,
                    reviewedBy,
                    reviewNote,
                    reviewedAt), true);
            if (StringUtils.hasText(fromAddress)) {
                helper.setFrom(fromAddress);
            }

            javaMailSender.send(mimeMessage);
            log.info("Sending subscription-reviewed HTML email to {} with decision {}", userEmail, decision);
        } catch (MessagingException exception) {
            log.warn("Failed to build HTML subscription-reviewed email for {}, fallback to text", userEmail,
                    exception);
            sendSubscriptionReviewedEmailFallback(
                    userEmail,
                    userFullName,
                    subscriptionId,
                    planName,
                    purchasedPrice,
                    decision,
                    reviewedBy,
                    reviewNote,
                    reviewedAt,
                    subject);
        }
    }

    private void sendSubscriptionReviewedEmailFallback(
            String userEmail,
            String userFullName,
            Long subscriptionId,
            String planName,
            BigDecimal purchasedPrice,
            String decision,
            String reviewedBy,
            String reviewNote,
            String reviewedAt,
            String subject) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(userEmail);
        message.setSubject(subject);

        String safeName = StringUtils.hasText(userFullName) ? userFullName : "User";
        String safePlanName = StringUtils.hasText(planName) ? planName : "Unknown plan";
        String safePrice = purchasedPrice == null ? "N/A" : purchasedPrice.toPlainString();
        boolean approved = isApprovedDecision(decision);
        boolean cancelled = isCancelledDecision(decision);
        String safeDecision = resolveDecisionLabel(decision);
        String safeReviewedBy = StringUtils.hasText(reviewedBy) ? reviewedBy : DEFAULT_CHANGED_BY;
        String safeReviewNote = StringUtils.hasText(reviewNote) ? reviewNote : "Khong co ghi chu";
        String safeReviewedAt = StringUtils.hasText(reviewedAt) ? reviewedAt : DEFAULT_CHANGED_AT;
        String headline = approved
                ? "Yeu cau Premium cua ban da duoc duyet."
                : cancelled
                        ? "Goi Premium cua ban da bi huy boi quan tri vien."
                        : "Yeu cau Premium cua ban da bi tu choi.";

        message.setText("Hello " + safeName + ",\n\n"
                + headline + "\n"
                + "Subscription ID: " + subscriptionId + "\n"
                + "Goi: " + safePlanName + "\n"
                + "So tien: " + safePrice + "\n"
                + "Ket qua: " + safeDecision + "\n"
                + "Nguoi duyet: " + safeReviewedBy + "\n"
                + "Ghi chu: " + safeReviewNote + "\n"
                + "Thoi diem duyet: " + safeReviewedAt + "\n\n"
                + "Vui long dang nhap ExamBank de xem chi tiet.");

        if (StringUtils.hasText(fromAddress)) {
            message.setFrom(fromAddress);
        }

        javaMailSender.send(message);
        log.info("Sending subscription-reviewed text email to {} with decision {}", userEmail, decision);
    }

    private String buildSubscriptionReviewedHtml(
            String userFullName,
            Long subscriptionId,
            String planName,
            BigDecimal purchasedPrice,
            String decision,
            String reviewedBy,
            String reviewNote,
            String reviewedAt) {
        boolean approved = isApprovedDecision(decision);
        boolean cancelled = isCancelledDecision(decision);
        String safeName = StringUtils.hasText(userFullName) ? escapeHtml(userFullName) : "User";
        String safePlanName = StringUtils.hasText(planName) ? escapeHtml(planName) : "Unknown plan";
        String safePrice = purchasedPrice == null ? "N/A" : escapeHtml(purchasedPrice.toPlainString());
        String safeDecision = escapeHtml(resolveDecisionLabel(decision));
        String safeReviewedBy = StringUtils.hasText(reviewedBy) ? escapeHtml(reviewedBy) : DEFAULT_CHANGED_BY;
        String safeReviewNote = StringUtils.hasText(reviewNote) ? escapeHtml(reviewNote) : "Khong co ghi chu";
        String safeReviewedAt = StringUtils.hasText(reviewedAt) ? escapeHtml(reviewedAt) : DEFAULT_CHANGED_AT;
        String safeSubscriptionId = subscriptionId == null ? "-" : String.valueOf(subscriptionId);
        String toneColor = approved ? "#15803d" : cancelled ? "#b45309" : "#b91c1c";
        String boxBackground = approved ? "#f0fdf4" : cancelled ? "#fffbeb" : "#fef2f2";
        String boxBorder = approved ? "#bbf7d0" : cancelled ? "#fcd34d" : "#fecaca";
        String headline = approved
                ? "Yeu cau cua ban da duoc duyet"
                : cancelled
                        ? "Goi Premium cua ban da bi huy"
                        : "Yeu cau cua ban da bi tu choi";
        String intro = approved
                ? "Xin chao <strong>" + safeName + "</strong>, yeu cau Premium cua ban vua duoc chap thuan."
                : cancelled
                        ? "Xin chao <strong>" + safeName
                                + "</strong>, goi Premium hien tai cua ban da bi huy boi quan tri vien."
                        : "Xin chao <strong>" + safeName
                                + "</strong>, yeu cau Premium cua ban da bi tu choi sau khi xem xet.";

        return "<html><body style='margin:0;padding:0;background:#f8fafc;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;'>"
                + "<table role='presentation' width='100%' cellspacing='0' cellpadding='0' style='padding:24px 0;'>"
                + "<tr><td align='center'>"
                + "<table role='presentation' width='640' cellspacing='0' cellpadding='0' style='background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;overflow:hidden;'>"
                + "<tr><td style='padding:18px 24px;background:linear-gradient(120deg,#0f172a,#1e293b);color:#ffffff;'>"
                + "<div style='font-size:20px;font-weight:700;letter-spacing:0.3px;'>ExamBank</div>"
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Ket qua duyet thanh toan Premium</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:" + toneColor
                + ";'>" + headline + "</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>" + intro + "</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:" + boxBackground
                + ";border:1px solid " + boxBorder + ";border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Subscription ID:</strong> "
                + safeSubscriptionId + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Goi:</strong> " + safePlanName + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>So tien:</strong> " + safePrice + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Ket qua:</strong> " + safeDecision + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Nguoi duyet:</strong> " + safeReviewedBy
                + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Ghi chu:</strong> " + safeReviewNote
                + "</div>"
                + "<div style='font-size:13px;'><strong>Thoi diem duyet:</strong> " + safeReviewedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Vui long dang nhap ExamBank de xem thong tin chi tiet va cac hanh dong tiep theo.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tu dong tu ExamBank Notification Service.</td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    public void sendSubscriptionExpiryReminderEmail(
            String userEmail,
            String userFullName,
            Long subscriptionId,
            String planName,
            BigDecimal purchasedPrice,
            String expiresAt,
            String remindedAt) {
        String subject = "ExamBank - Goi Premium cua ban se het han sau 3 ngay";

        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(userEmail);
            helper.setSubject(subject);
            helper.setText(buildSubscriptionExpiryReminderHtml(
                    userFullName,
                    subscriptionId,
                    planName,
                    purchasedPrice,
                    expiresAt,
                    remindedAt), true);
            if (StringUtils.hasText(fromAddress)) {
                helper.setFrom(fromAddress);
            }

            javaMailSender.send(mimeMessage);
            log.info("Sending subscription-expiry-reminder HTML email to {}", userEmail);
        } catch (MessagingException exception) {
            log.warn("Failed to build HTML subscription-expiry-reminder email for {}, fallback to text", userEmail,
                    exception);
            sendSubscriptionExpiryReminderEmailFallback(
                    userEmail,
                    userFullName,
                    subscriptionId,
                    planName,
                    purchasedPrice,
                    expiresAt,
                    remindedAt,
                    subject);
        }
    }

    private void sendSubscriptionExpiryReminderEmailFallback(
            String userEmail,
            String userFullName,
            Long subscriptionId,
            String planName,
            BigDecimal purchasedPrice,
            String expiresAt,
            String remindedAt,
            String subject) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(userEmail);
        message.setSubject(subject);

        String safeName = StringUtils.hasText(userFullName) ? userFullName : "User";
        String safePlanName = StringUtils.hasText(planName) ? planName : "Unknown plan";
        String safePrice = purchasedPrice == null ? "N/A" : purchasedPrice.toPlainString();
        String safeExpiresAt = StringUtils.hasText(expiresAt) ? expiresAt : DEFAULT_CHANGED_AT;
        String safeRemindedAt = StringUtils.hasText(remindedAt) ? remindedAt : DEFAULT_CHANGED_AT;

        message.setText("Hello " + safeName + ",\n\n"
                + "Goi Premium cua ban se het han trong vong 3 ngay toi.\n"
                + "Subscription ID: " + subscriptionId + "\n"
                + "Goi: " + safePlanName + "\n"
                + "So tien: " + safePrice + "\n"
                + "Het han luc: " + safeExpiresAt + "\n"
                + "Thong bao duoc gui luc: " + safeRemindedAt + "\n\n"
                + "Vui long gia han de tranh gian doan quyen loi Premium.");

        if (StringUtils.hasText(fromAddress)) {
            message.setFrom(fromAddress);
        }

        javaMailSender.send(message);
        log.info("Sending subscription-expiry-reminder text email to {}", userEmail);
    }

    private String buildSubscriptionExpiryReminderHtml(
            String userFullName,
            Long subscriptionId,
            String planName,
            BigDecimal purchasedPrice,
            String expiresAt,
            String remindedAt) {
        String safeName = StringUtils.hasText(userFullName) ? escapeHtml(userFullName) : "User";
        String safePlanName = StringUtils.hasText(planName) ? escapeHtml(planName) : "Unknown plan";
        String safePrice = purchasedPrice == null ? "N/A" : escapeHtml(purchasedPrice.toPlainString());
        String safeExpiresAt = StringUtils.hasText(expiresAt) ? escapeHtml(expiresAt) : DEFAULT_CHANGED_AT;
        String safeRemindedAt = StringUtils.hasText(remindedAt) ? escapeHtml(remindedAt) : DEFAULT_CHANGED_AT;
        String safeSubscriptionId = subscriptionId == null ? "-" : String.valueOf(subscriptionId);

        return "<html><body style='margin:0;padding:0;background:#f8fafc;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;'>"
                + "<table role='presentation' width='100%' cellspacing='0' cellpadding='0' style='padding:24px 0;'>"
                + "<tr><td align='center'>"
                + "<table role='presentation' width='640' cellspacing='0' cellpadding='0' style='background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;overflow:hidden;'>"
                + "<tr><td style='padding:18px 24px;background:linear-gradient(120deg,#0f172a,#1e293b);color:#ffffff;'>"
                + "<div style='font-size:20px;font-weight:700;letter-spacing:0.3px;'>ExamBank</div>"
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Thong bao nhac han Premium</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#b45309;'>Goi Premium sap het han</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Xin chao <strong>" + safeName
                + "</strong>, goi Premium cua ban se het han trong 3 ngay toi. Vui long gia han de duy tri quyen loi.</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:#fffbeb;border:1px solid #fcd34d;border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Subscription ID:</strong> "
                + safeSubscriptionId + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Goi:</strong> " + safePlanName + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>So tien:</strong> " + safePrice + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Het han luc:</strong> " + safeExpiresAt
                + "</div>"
                + "<div style='font-size:13px;'><strong>Thong bao gui luc:</strong> " + safeRemindedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Truy cap trang quan ly goi de gia han ngay khi can.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tu dong tu ExamBank Notification Service.</td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    private boolean isApprovedDecision(String decision) {
        return DECISION_APPROVED.equalsIgnoreCase(decision);
    }

    private boolean isCancelledDecision(String decision) {
        return DECISION_CANCELLED.equalsIgnoreCase(decision);
    }

    private String resolveReviewedSubject(String decision) {
        if (isApprovedDecision(decision)) {
            return "ExamBank - Yeu cau Premium cua ban da duoc duyet";
        }
        if (isCancelledDecision(decision)) {
            return "ExamBank - Goi Premium cua ban da bi huy";
        }
        return "ExamBank - Yeu cau Premium cua ban da bi tu choi";
    }

    private String resolveDecisionLabel(String decision) {
        if (isApprovedDecision(decision)) {
            return DECISION_APPROVED;
        }
        if (isCancelledDecision(decision)) {
            return DECISION_CANCELLED;
        }
        if (DECISION_REJECTED.equalsIgnoreCase(decision)) {
            return DECISION_REJECTED;
        }
        return StringUtils.hasText(decision) ? decision.trim().toUpperCase() : "UNKNOWN";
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

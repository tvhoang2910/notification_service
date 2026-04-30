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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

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
    private final String frontendBaseUrl;

    public EmailOtpMailService(
            JavaMailSender javaMailSender,
            @Value("${notification.email.from:}") String fromAddress,
            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.javaMailSender = javaMailSender;
        this.fromAddress = fromAddress;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    public void sendOtpEmail(String toEmail, String otp, String purpose) {
        if ("ACCOUNT_ACTIVATION".equalsIgnoreCase(purpose)) {
            try {
                MimeMessage mimeMessage = javaMailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
                helper.setTo(toEmail);
                helper.setSubject("ExamBank - Kích hoạt tài khoản của bạn");
                
                String safeOtp = escapeHtml(otp);
                String encodedEmail = URLEncoder.encode(toEmail, StandardCharsets.UTF_8);
                String activationUrl = frontendBaseUrl + "/activate?email=" + encodedEmail + "&otp=" + otp;
                String safeUrl = escapeHtml(activationUrl);

                String html = "<html><body style='margin:0;padding:0;background:#f8fafc;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;'>"
                        + "<table role='presentation' width='100%' cellspacing='0' cellpadding='0' style='padding:24px 0;'>"
                        + "<tr><td align='center'>"
                        + "<table role='presentation' width='640' cellspacing='0' cellpadding='0' style='background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;overflow:hidden;'>"
                        + "<tr><td style='padding:18px 24px;background:linear-gradient(120deg,#0f172a,#1e293b);color:#ffffff;'>"
                        + "<div style='font-size:20px;font-weight:700;letter-spacing:0.3px;'>ExamBank</div>"
                        + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Kích hoạt tài khoản</div>"
                        + "</td></tr>"
                        + "<tr><td style='padding:24px;'>"
                        + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#0369a1;'>Chào mừng bạn đến với ExamBank</h2>"
                        + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Tài khoản của bạn đã được tạo. Vui lòng sử dụng mã OTP dưới đây hoặc click vào nút để kích hoạt tài khoản.</p>"
                        + "<div style='margin:16px 0;padding:14px 16px;background:#f0f9ff;border:1px solid #bae6fd;border-radius:10px;text-align:center;'>"
                        + "<div style='font-size:14px;margin-bottom:8px;'><strong>Mã OTP của bạn:</strong></div>"
                        + "<div style='font-size:24px;font-weight:bold;letter-spacing:4px;color:#0369a1;'>" + safeOtp + "</div>"
                        + "</div>"
                        + "<div style='text-align:center;margin:24px 0;'>"
                        + "<a href='" + safeUrl + "' style='background:#0f172a;color:#ffffff;padding:12px 24px;text-decoration:none;border-radius:8px;font-weight:bold;display:inline-block;'>Kích hoạt ngay</a>"
                        + "</div>"
                        + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Nếu nút trên không hoạt động, bạn có thể copy link sau vào trình duyệt:<br><a href='" + safeUrl + "' style='color:#0369a1;word-break:break-all;'>" + safeUrl + "</a></p>"
                        + "</td></tr>"
                        + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tự động từ ExamBank Notification Service.</td></tr>"
                        + "</table></td></tr></table></body></html>";

                helper.setText(html, true);
                if (StringUtils.hasText(fromAddress)) {
                    helper.setFrom(fromAddress);
                }

                javaMailSender.send(mimeMessage);
                log.info("Sending ACCOUNT_ACTIVATION HTML email to {}", toEmail);
                return;
            } catch (MessagingException exception) {
                log.warn("Failed to build HTML ACCOUNT_ACTIVATION email for {}, fallback to text", toEmail, exception);
            }
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        if (PURPOSE_EMAIL_VERIFICATION.equalsIgnoreCase(purpose)) {
            message.setSubject("ExamBank email verification code");
            message.setText("Your email verification OTP is: " + otp
                    + "\nPlease verify your account to activate sign-in.");
        } else if ("ACCOUNT_ACTIVATION".equalsIgnoreCase(purpose)) {
            String encodedEmail = URLEncoder.encode(toEmail, StandardCharsets.UTF_8);
            String activationUrl = frontendBaseUrl + "/activate?email=" + encodedEmail + "&otp=" + otp;
            message.setSubject("ExamBank - Kích hoạt tài khoản của bạn");
            message.setText("Chào mừng bạn đến với ExamBank!\n\n"
                    + "Mã OTP kích hoạt của bạn là: " + otp + "\n\n"
                    + "Hoặc bạn có thể click vào link sau để kích hoạt tài khoản:\n"
                    + activationUrl);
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
            helper.setSubject("Thông báo khóa tài khoản ExamBank");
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
            helper.setSubject("Thông báo mở khóa tài khoản ExamBank");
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
        message.setSubject("Thông báo khóa tài khoản ExamBank");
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
        message.setSubject("Thông báo mở khóa tài khoản ExamBank");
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
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Thông báo hệ thống tài khoản</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#b91c1c;'>Tài khoản của bạn đã bị khóa</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Xin chào <strong>" + safeName
                + "</strong>, tài khoản của bạn đã bị khóa bởi quản trị viên.</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:#fef2f2;border:1px solid #fecaca;border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Lý do:</strong> " + safeReason + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Người thao tác:</strong> " + safeChangedBy
                + "</div>"
                + "<div style='font-size:13px;'><strong>Thời điểm:</strong> " + safeChangedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Nếu bạn cần hỗ trợ hoặc cho rằng đây là nhầm lẫn, vui lòng liên hệ bộ phận vận hành.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tự động từ ExamBank Notification Service.</td></tr>"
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
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Thông báo hệ thống tài khoản</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#15803d;'>Tài khoản của bạn đã được mở khóa</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Xin chào <strong>" + safeName
                + "</strong>, tài khoản của bạn đã được mở khóa bởi quản trị viên.</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:#f0fdf4;border:1px solid #bbf7d0;border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Lý do:</strong> " + safeReason + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Người thao tác:</strong> " + safeChangedBy
                + "</div>"
                + "<div style='font-size:13px;'><strong>Thời điểm:</strong> " + safeChangedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Bạn có thể đăng nhập lại vào ExamBank ngay bây giờ.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tự động từ ExamBank Notification Service.</td></tr>"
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
            helper.setSubject("ExamBank - Có yêu cầu cần duyệt thanh toán Premium");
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
        message.setSubject("ExamBank - Có yêu cầu cần duyệt thanh toán Premium");

        String safeReviewerName = StringUtils.hasText(reviewerFullName) ? reviewerFullName : "Reviewer";
        String safeUserName = StringUtils.hasText(userFullName) ? userFullName : "Unknown user";
        String safeUserEmail = StringUtils.hasText(userEmail) ? userEmail : "unknown@email";
        String safePlanName = StringUtils.hasText(planName) ? planName : "Unknown plan";
        String safePrice = purchasedPrice == null ? "N/A" : purchasedPrice.toPlainString();
        String safeTransactionRef = StringUtils.hasText(transactionRef) ? transactionRef : "-";
        String safeBillImageUrl = StringUtils.hasText(billImageUrl) ? billImageUrl : "-";
        String safeSubmittedAt = StringUtils.hasText(submittedAt) ? submittedAt : DEFAULT_CHANGED_AT;

        message.setText("Hello " + safeReviewerName + ",\n\n"
                + "Có yêu cầu thanh toán Premium cần duyệt.\n"
                + "Subscription ID: " + subscriptionId + "\n"
                + "Người gửi: " + safeUserName + " (" + safeUserEmail + ")\n"
                + "Gói: " + safePlanName + "\n"
                + "Số tiền: " + safePrice + "\n"
                + "Mã giao dịch: " + safeTransactionRef + "\n"
                + "Bill: " + safeBillImageUrl + "\n"
                + "Thời điểm gửi: " + safeSubmittedAt + "\n\n"
                + "Vui lòng truy cập trang duyệt thanh toán để xử lý.");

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
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Thông báo duyệt thanh toán Premium</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#0369a1;'>Có yêu cầu cần duyệt</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Xin chào <strong>" + safeReviewerName
                + "</strong>, hệ thống vừa ghi nhận một yêu cầu thanh toán cần bạn kiểm tra.</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:#f0f9ff;border:1px solid #bae6fd;border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Subscription ID:</strong> "
                + safeSubscriptionId + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Người gửi:</strong> " + safeUserName + " ("
                + safeUserEmail + ")</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Gói:</strong> " + safePlanName + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Số tiền:</strong> " + safePrice + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Mã giao dịch:</strong> " + safeTransactionRef
                + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Bill:</strong> " + safeBillImageUrl + "</div>"
                + "<div style='font-size:13px;'><strong>Thời điểm gửi:</strong> " + safeSubmittedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Vui lòng truy cập trang duyệt thanh toán để xử lý yêu cầu này.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tự động từ ExamBank Notification Service.</td></tr>"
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
        String safeReviewNote = StringUtils.hasText(reviewNote) ? reviewNote : "Không có ghi chú";
        String safeReviewedAt = StringUtils.hasText(reviewedAt) ? reviewedAt : DEFAULT_CHANGED_AT;
        String headline = approved
                ? "Yêu cầu Premium của bạn đã được duyệt."
                : cancelled
                        ? "Gói Premium của bạn đã bị hủy bởi quản trị viên."
                        : "Yêu cầu Premium của bạn đã bị từ chối.";

        message.setText("Hello " + safeName + ",\n\n"
                + headline + "\n"
                + "Subscription ID: " + subscriptionId + "\n"
                + "Gói: " + safePlanName + "\n"
                + "Số tiền: " + safePrice + "\n"
                + "Kết quả: " + safeDecision + "\n"
                + "Người duyệt: " + safeReviewedBy + "\n"
                + "Ghi chú: " + safeReviewNote + "\n"
                + "Thời điểm duyệt: " + safeReviewedAt + "\n\n"
                + "Vui lòng đăng nhập ExamBank để xem chi tiết.");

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
        String safeReviewNote = StringUtils.hasText(reviewNote) ? escapeHtml(reviewNote) : "Không có ghi chú";
        String safeReviewedAt = StringUtils.hasText(reviewedAt) ? escapeHtml(reviewedAt) : DEFAULT_CHANGED_AT;
        String safeSubscriptionId = subscriptionId == null ? "-" : String.valueOf(subscriptionId);
        String toneColor = approved ? "#15803d" : cancelled ? "#b45309" : "#b91c1c";
        String boxBackground = approved ? "#f0fdf4" : cancelled ? "#fffbeb" : "#fef2f2";
        String boxBorder = approved ? "#bbf7d0" : cancelled ? "#fcd34d" : "#fecaca";
        String headline = approved
                ? "Yêu cầu của bạn đã được duyệt"
                : cancelled
                        ? "Gói Premium của bạn đã bị hủy"
                        : "Yêu cầu của bạn đã bị từ chối";
        String intro = approved
                ? "Xin chào <strong>" + safeName + "</strong>, yêu cầu Premium của bạn vừa được chấp thuận."
                : cancelled
                        ? "Xin chào <strong>" + safeName
                                + "</strong>, gói Premium hiện tại của bạn đã bị hủy bởi quản trị viên."
                        : "Xin chào <strong>" + safeName
                                + "</strong>, yêu cầu Premium của bạn đã bị từ chối sau khi xem xét.";

        return "<html><body style='margin:0;padding:0;background:#f8fafc;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;'>"
                + "<table role='presentation' width='100%' cellspacing='0' cellpadding='0' style='padding:24px 0;'>"
                + "<tr><td align='center'>"
                + "<table role='presentation' width='640' cellspacing='0' cellpadding='0' style='background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;overflow:hidden;'>"
                + "<tr><td style='padding:18px 24px;background:linear-gradient(120deg,#0f172a,#1e293b);color:#ffffff;'>"
                + "<div style='font-size:20px;font-weight:700;letter-spacing:0.3px;'>ExamBank</div>"
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Kết quả duyệt thanh toán Premium</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:" + toneColor
                + ";'>" + headline + "</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>" + intro + "</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:" + boxBackground
                + ";border:1px solid " + boxBorder + ";border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Subscription ID:</strong> "
                + safeSubscriptionId + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Gói:</strong> " + safePlanName + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Số tiền:</strong> " + safePrice + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Kết quả:</strong> " + safeDecision + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Người duyệt:</strong> " + safeReviewedBy
                + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Ghi chú:</strong> " + safeReviewNote
                + "</div>"
                + "<div style='font-size:13px;'><strong>Thời điểm duyệt:</strong> " + safeReviewedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Vui lòng đăng nhập ExamBank để xem thông tin chi tiết và các hành động tiếp theo.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tự động từ ExamBank Notification Service.</td></tr>"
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
        String subject = "ExamBank - Gói Premium của bạn sẽ hết hạn sau 3 ngày";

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
                + "Gói Premium của bạn sẽ hết hạn trong vòng 3 ngày tới.\n"
                + "Subscription ID: " + subscriptionId + "\n"
                + "Gói: " + safePlanName + "\n"
                + "Số tiền: " + safePrice + "\n"
                + "Hết hạn lúc: " + safeExpiresAt + "\n"
                + "Thông báo được gửi lúc: " + safeRemindedAt + "\n\n"
                + "Vui lòng gia hạn để tránh gián đoạn quyền lợi Premium.");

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
                + "<div style='margin-top:6px;font-size:13px;opacity:0.85;'>Thông báo nhắc hạn Premium</div>"
                + "</td></tr>"
                + "<tr><td style='padding:24px;'>"
                + "<h2 style='margin:0 0 12px 0;font-size:22px;color:#b45309;'>Gói Premium sắp hết hạn</h2>"
                + "<p style='margin:0 0 12px 0;font-size:14px;line-height:1.6;'>Xin chào <strong>" + safeName
                + "</strong>, gói Premium của bạn sẽ hết hạn trong 3 ngày tới. Vui lòng gia hạn để duy trì quyền lợi.</p>"
                + "<div style='margin:16px 0;padding:14px 16px;background:#fffbeb;border:1px solid #fcd34d;border-radius:10px;'>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Subscription ID:</strong> "
                + safeSubscriptionId + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Gói:</strong> " + safePlanName + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Số tiền:</strong> " + safePrice + "</div>"
                + "<div style='font-size:13px;margin-bottom:8px;'><strong>Hết hạn lúc:</strong> " + safeExpiresAt
                + "</div>"
                + "<div style='font-size:13px;'><strong>Thông báo gửi lúc:</strong> " + safeRemindedAt + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#334155;'>Truy cập trang quản lý gói để gia hạn ngay khi cần.</p>"
                + "</td></tr>"
                + "<tr><td style='padding:14px 24px;background:#f8fafc;font-size:12px;color:#64748b;'>Email tự động từ ExamBank Notification Service.</td></tr>"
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
            return "ExamBank - Yêu cầu Premium của bạn đã được duyệt";
        }
        if (isCancelledDecision(decision)) {
            return "ExamBank - Gói Premium của bạn đã bị hủy";
        }
        return "ExamBank - Yêu cầu Premium của bạn đã bị từ chối";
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

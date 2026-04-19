package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.AdminAlertMessage;
import com.exam_bank.notification_service.dto.PushSubscription;
import com.exam_bank.notification_service.dto.SubscriptionExpiryReminderMessage;
import com.exam_bank.notification_service.dto.SubscriptionReviewRequestedMessage;
import com.exam_bank.notification_service.dto.SubscriptionReviewedMessage;
import com.exam_bank.notification_service.service.PushSubscriptionProjectionService;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import org.apache.http.HttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
@ConditionalOnBean(PushService.class)
public class WebPushConsumer {

    private static final Logger log = LoggerFactory.getLogger(WebPushConsumer.class);

    private final PushService pushService;
    private final PushSubscriptionProjectionService projectionService;

    public WebPushConsumer(PushService pushService, PushSubscriptionProjectionService projectionService) {
        this.pushService = pushService;
        this.projectionService = projectionService;
    }

    @RabbitListener(queues = "${auth.notification.web-push-subscription-review-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void handleReviewRequested(SubscriptionReviewRequestedMessage message) {
        if (message == null || message.getReviewerUserId() == null) {
            throw new AmqpRejectAndDontRequeueException("Invalid webpush review-requested payload");
        }

        log.info("Processing web-push for review-requested: subscriptionId={}, reviewerUserId={}",
                message.getSubscriptionId(), message.getReviewerUserId());

        List<PushSubscription> subscriptions = fetchSubscriptions(message.getReviewerUserId());
        if (subscriptions.isEmpty()) {
            log.info("No active push subscriptions for reviewerUserId={}", message.getReviewerUserId());
            return;
        }

        String title = "Yêu cầu duyệt Premium mới";
        String body = message.getUserFullName() + " — " + message.getPlanName();
        String payload = String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"url\":\"/contributor/subscription-reviews\"}",
                escapeJson(title), escapeJson(body));

        for (PushSubscription sub : subscriptions) {
            sendPush(sub, payload, "userId:" + message.getReviewerUserId());
        }
    }

    @RabbitListener(queues = "${auth.notification.web-push-subscription-reviewed-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void handleReviewed(SubscriptionReviewedMessage message) {
        if (message == null || message.getSubscriberUserId() == null) {
            throw new AmqpRejectAndDontRequeueException("Invalid webpush reviewed payload");
        }

        log.info("Processing web-push for reviewed: subscriptionId={}, subscriberUserId={}",
                message.getSubscriptionId(), message.getSubscriberUserId());

        List<PushSubscription> subscriptions = fetchSubscriptions(message.getSubscriberUserId());
        if (subscriptions.isEmpty()) {
            log.info("No active push subscriptions for subscriberUserId={}", message.getSubscriberUserId());
            return;
        }

        String decision = message.getDecision() == null ? "" : message.getDecision().trim().toUpperCase(Locale.ROOT);
        String title;
        String body;
        if ("APPROVED".equals(decision)) {
            title = "Yêu cầu Premium của bạn đã được duyệt";
            body = "Đã duyệt: " + message.getPlanName();
        } else if ("CANCELLED".equals(decision)) {
            title = "Gói Premium của bạn đã bị hủy";
            body = "Đã hủy bởi quản trị viên: " + message.getPlanName();
        } else {
            title = "Yêu cầu Premium của bạn đã bị từ chối";
            body = "Không được duyệt: " + message.getPlanName();
        }
        String payload = String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"url\":\"/dashboard/subscription-payments\"}",
                escapeJson(title), escapeJson(body));

        for (PushSubscription sub : subscriptions) {
            sendPush(sub, payload, "userId:" + message.getSubscriberUserId());
        }
    }

    @RabbitListener(queues = "${auth.notification.web-push-subscription-expiry-reminder-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void handleExpiryReminder(SubscriptionExpiryReminderMessage message) {
        if (message == null || message.getSubscriberUserId() == null) {
            throw new AmqpRejectAndDontRequeueException("Invalid webpush subscription-expiry-reminder payload");
        }

        log.info("Processing web-push for expiry-reminder: subscriptionId={}, subscriberUserId={}",
                message.getSubscriptionId(), message.getSubscriberUserId());

        List<PushSubscription> subscriptions = fetchSubscriptions(message.getSubscriberUserId());
        if (subscriptions.isEmpty()) {
            log.info("No active push subscriptions for subscriberUserId={}", message.getSubscriberUserId());
            return;
        }

        String title = "Gói Premium sắp hết hạn";
        String body = String.format("%s sẽ hết hạn vào %s",
                message.getPlanName() == null ? "Gói Premium" : message.getPlanName(),
                message.getExpiresAt() == null ? "soon" : message.getExpiresAt());
        String payload = String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"url\":\"/dashboard/subscription-payments\"}",
                escapeJson(title), escapeJson(body));

        for (PushSubscription sub : subscriptions) {
            sendPush(sub, payload, "userId:" + message.getSubscriberUserId());
        }
    }

    @RabbitListener(queues = "${auth.notification.admin-alert-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void handleAdminAlert(AdminAlertMessage message) {
        if (message == null) {
            log.warn("Invalid admin alert message, skipping");
            return;
        }

        log.info("Processing admin alert: type={}, targetRoles={}, title={}, metadata={}",
                message.getType(), message.getTargetRoles(), message.getTitle(), message.getMetadata());

        String payload = buildPayload(message);

        List<Long> targetUserIds = extractTargetUserIds(message.getMetadata());
        if (!targetUserIds.isEmpty()) {
            for (Long userId : targetUserIds) {
                List<PushSubscription> subscriptions = fetchSubscriptions(userId);
                for (PushSubscription sub : subscriptions) {
                    sendPush(sub, payload, "userId:" + userId);
                }
            }
            return;
        }

        if (message.getTargetRoles() == null || message.getTargetRoles().isEmpty()) {
            log.warn("Admin alert has no targetUserIds or targetRoles, skipping");
            return;
        }

        for (String role : message.getTargetRoles()) {
            List<PushSubscription> subscriptions = fetchSubscriptionsByRole(role);
            for (PushSubscription sub : subscriptions) {
                sendPush(sub, payload, "role:" + role);
            }
        }
    }

    private String buildPayload(AdminAlertMessage message) {
        String type = message.getType() != null ? message.getType().trim().toUpperCase(Locale.ROOT) : "";
        if ("ACHIEVEMENT_UNLOCKED".equals(type)) {
            return buildAchievementUnlockedPayload(message);
        }
        if ("STREAK_QUALIFIED".equals(type)) {
            return buildStreakQualifiedPayload(message);
        }

        String url = message.getUrl() != null ? message.getUrl() : "/";
        return String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"url\":\"%s\",\"tag\":\"admin-alert\"}",
                escapeJson(message.getTitle()),
                escapeJson(message.getBody()),
                escapeJson(url));
    }

    private String buildAchievementUnlockedPayload(AdminAlertMessage message) {
        String title = "Bạn đã đạt thành tựu mới";
        List<String> names = extractAchievementNames(message.getMetadata());
        String body;
        if (!names.isEmpty()) {
            body = names.size() == 1
                    ? "Chúc mừng! Bạn vừa mở khóa: " + names.getFirst()
                    : "Chúc mừng! Bạn vừa mở khóa: " + String.join(", ", names);
        } else {
            body = message.getBody() != null && !message.getBody().isBlank()
                    ? message.getBody()
                    : "Bạn vừa mở khóa thêm thành tựu học tập.";
        }

        return String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"url\":\"%s\",\"tag\":\"achievement-unlocked\"}",
                escapeJson(title),
                escapeJson(body),
                "/dashboard/gamification");
    }

    private String buildStreakQualifiedPayload(AdminAlertMessage message) {
        int streakDays = parsePositiveInt(
                message.getMetadata() != null ? message.getMetadata().get("streakDays") : null);
        int todayStudyMinutes = parsePositiveInt(
                message.getMetadata() != null ? message.getMetadata().get("todayStudyMinutes") : null);

        String title = "Streak của bạn vừa tăng";
        String body;
        if (streakDays > 0 && todayStudyMinutes > 0) {
            body = String.format("Bạn đã giữ streak %d ngày liên tiếp (%d phút hôm nay).", streakDays,
                    todayStudyMinutes);
        } else if (streakDays > 0) {
            body = String.format("Bạn đã giữ streak %d ngày liên tiếp. Giữ phong độ nhé!", streakDays);
        } else {
            body = "Bạn vừa hoàn thành mục tiêu học hôm nay. Tiếp tục giữ nhịp nhé!";
        }

        return String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"url\":\"%s\",\"tag\":\"streak-qualified\"}",
                escapeJson(title),
                escapeJson(body),
                "/dashboard/gamification");
    }

    private List<String> extractAchievementNames(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return List.of();
        }

        Object rawNames = metadata.get("achievementNames");
        if (!(rawNames instanceof Collection<?> rawCollection) || rawCollection.isEmpty()) {
            return List.of();
        }

        return rawCollection.stream()
                .filter(item -> item != null)
                .map(String::valueOf)
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .distinct()
                .toList();
    }

    private int parsePositiveInt(Object raw) {
        if (raw instanceof Number number) {
            int value = number.intValue();
            return value > 0 ? value : 0;
        }
        if (raw instanceof String text) {
            try {
                int value = Integer.parseInt(text.trim());
                return value > 0 ? value : 0;
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private List<PushSubscription> fetchSubscriptionsByRole(String role) {
        if (role == null || role.isBlank()) {
            return List.of();
        }
        return projectionService.getSubscriptionsByRole(role.toUpperCase(Locale.ROOT));
    }

    private List<Long> extractTargetUserIds(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return List.of();
        }

        Set<Long> userIds = new LinkedHashSet<>();
        Object single = metadata.get("targetUserId");
        Long singleUserId = parseUserId(single);
        if (singleUserId != null) {
            userIds.add(singleUserId);
        }

        Object many = metadata.get("targetUserIds");
        if (many instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                Long id = parseUserId(item);
                if (id != null) {
                    userIds.add(id);
                }
            }
        }

        return new ArrayList<>(userIds);
    }

    private Long parseUserId(Object raw) {
        if (raw instanceof Number number) {
            long value = number.longValue();
            return value > 0 ? value : null;
        }
        if (raw instanceof String text) {
            try {
                long value = Long.parseLong(text.trim());
                return value > 0 ? value : null;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private void sendPush(PushSubscription sub, String payload, String context) {
        try {
            Subscription webPushSub = new Subscription(
                    sub.getEndpoint(),
                    new Subscription.Keys(sub.getP256dh(), sub.getAuth()));

            Notification notification = new Notification(webPushSub, payload);
            HttpResponse response = pushService.send(notification, Encoding.AESGCM);

            int statusCode = response.getStatusLine().getStatusCode();
            if (statusCode >= 200 && statusCode < 300) {
                log.info("Web-push sent to endpoint={} for context={}",
                        maskEndpoint(sub.getEndpoint()), context);
            } else {
                log.warn("Web-push to endpoint={} returned status {}: {}",
                        maskEndpoint(sub.getEndpoint()), statusCode, response.getStatusLine().getReasonPhrase());
            }
        } catch (Exception e) {
            log.error("Failed to send web-push to endpoint={}: {}",
                    maskEndpoint(sub.getEndpoint()), e.getMessage());
        }
    }

    private List<PushSubscription> fetchSubscriptions(Long userId) {
        return projectionService.getSubscriptionsByUserId(userId);
    }

    private String escapeJson(String s) {
        if (s == null)
            return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private String maskEndpoint(String endpoint) {
        if (endpoint == null || endpoint.length() < 20)
            return "***";
        return endpoint.substring(0, 10) + "***" + endpoint.substring(endpoint.length() - 5);
    }
}

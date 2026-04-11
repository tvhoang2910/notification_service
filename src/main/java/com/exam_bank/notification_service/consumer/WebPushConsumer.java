package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_contract.dto.AdminAlertMessage;
import com.exam_bank.notification_contract.dto.PushSubscription;
import com.exam_bank.notification_contract.dto.SubscriptionReviewRequestedMessage;
import com.exam_bank.notification_contract.dto.SubscriptionReviewedMessage;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import org.apache.http.HttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class WebPushConsumer {

    private static final Logger log = LoggerFactory.getLogger(WebPushConsumer.class);

    private final PushService pushService;
    private final RestTemplate restTemplate;

    @Value("${auth.service.base-url}")
    private String authServiceBaseUrl;

    @Value("${notification.internal-token}")
    private String internalToken;

    public WebPushConsumer(PushService pushService, RestTemplate restTemplate) {
        this.pushService = pushService;
        this.restTemplate = restTemplate;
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

        String title = "Yêu cầu Premium của bạn đã được duyệt";
        String body = message.getDecision() + ": " + message.getPlanName();
        String payload = String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"url\":\"/subscription/requests\"}",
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
        String url = message.getUrl() != null ? message.getUrl() : "/";
        return String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"url\":\"%s\",\"tag\":\"admin-alert\"}",
                escapeJson(message.getTitle()),
                escapeJson(message.getBody()),
                escapeJson(url));
    }

    private List<PushSubscription> fetchSubscriptionsByRole(String role) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Internal-Token", internalToken);
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            String url = authServiceBaseUrl + "/api/v1/auth/push-subscription/role/" + role.toUpperCase();
            ResponseEntity<List<PushSubscription>> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity,
                    new ParameterizedTypeReference<List<PushSubscription>>() {
                    });
            return response.getBody() != null ? response.getBody() : List.of();
        } catch (Exception e) {
            log.error("Failed to fetch push subscriptions for role={}: {}", role, e.getMessage());
            return List.of();
        }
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
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Internal-Token", internalToken);
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            String url = authServiceBaseUrl + "/api/v1/auth/push-subscription/user/" + userId;
            ResponseEntity<List<PushSubscription>> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, new ParameterizedTypeReference<List<PushSubscription>>() {
                    });
            return response.getBody() != null ? response.getBody() : List.of();
        } catch (Exception e) {
            log.error("Failed to fetch push subscriptions for userId={}: {}", userId, e.getMessage());
            return List.of();
        }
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


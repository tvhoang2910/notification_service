package com.exam_bank.notification_service.service;

import static org.springframework.util.StringUtils.hasText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

import com.exam_bank.notification_service.dto.PushSubscription;
import com.exam_bank.notification_service.dto.PushSubscriptionSyncMessage;
import com.exam_bank.notification_service.dto.UserProfileSyncMessage;

@Service
@RequiredArgsConstructor
public class PushSubscriptionProjectionService {

    private final AuthPushSubscriptionClient authPushSubscriptionClient;

    private final ConcurrentMap<Long, UserProjection> userProjectionByUserId = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, ConcurrentMap<String, PushSubscription>> subscriptionsByUserId = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Long> userIdByEndpoint = new ConcurrentHashMap<>();

    public void applyUserProfileSync(UserProfileSyncMessage message) {
        if (message == null || message.getUserId() == null || message.getUserId() <= 0) {
            return;
        }

        userProjectionByUserId.compute(message.getUserId(), (userId, existing) -> {
            String role = normalizeRole(message.getRole());
            Boolean active = message.getActive();
            if (existing == null) {
                return new UserProjection(role, active != null ? active : Boolean.TRUE);
            }

            String nextRole = role != null ? role : existing.role();
            boolean nextActive = active != null ? active : existing.active();
            return new UserProjection(nextRole, nextActive);
        });
    }

    public void applyPushSubscriptionSync(PushSubscriptionSyncMessage message) {
        if (message == null || message.getUserId() == null || message.getUserId() <= 0
                || !hasText(message.getEndpoint())) {
            return;
        }

        Long userId = message.getUserId();
        String endpoint = message.getEndpoint();
        boolean subscriptionActive = Boolean.TRUE.equals(message.getActive());

        userProjectionByUserId.compute(userId, (id, existing) -> {
            String role = normalizeRole(message.getRole());
            Boolean active = message.getUserActive();
            if (existing == null) {
                return new UserProjection(role, active != null ? active : Boolean.TRUE);
            }

            String nextRole = role != null ? role : existing.role();
            boolean nextActive = active != null ? active : existing.active();
            return new UserProjection(nextRole, nextActive);
        });

        Long previousUserId = userIdByEndpoint.put(endpoint, userId);
        if (previousUserId != null && !previousUserId.equals(userId)) {
            removeEndpointFromUser(previousUserId, endpoint);
        }

        if (!subscriptionActive) {
            removeEndpointFromUser(userId, endpoint);
            userIdByEndpoint.remove(endpoint, userId);
            return;
        }

        PushSubscription pushSubscription = new PushSubscription();
        pushSubscription.setEndpoint(endpoint);
        pushSubscription.setP256dh(message.getP256dh());
        pushSubscription.setAuth(message.getAuth());

        subscriptionsByUserId
                .computeIfAbsent(userId, ignored -> new ConcurrentHashMap<>())
                .put(endpoint, pushSubscription);
    }

    public List<PushSubscription> getSubscriptionsByUserId(Long userId) {
        if (userId == null || userId <= 0) {
            return List.of();
        }

        UserProjection projection = userProjectionByUserId.get(userId);
        if (projection != null && !projection.active()) {
            return List.of();
        }

        Map<String, PushSubscription> subscriptions = subscriptionsByUserId.get(userId);
        if (subscriptions == null || subscriptions.isEmpty()) {
            hydrateUserSubscriptions(userId);
            subscriptions = subscriptionsByUserId.get(userId);
        }

        if (subscriptions == null || subscriptions.isEmpty()) {
            return List.of();
        }

        return new ArrayList<>(subscriptions.values());
    }

    public List<PushSubscription> getSubscriptionsByRole(String role) {
        String normalizedRole = normalizeRole(role);
        if (!hasText(normalizedRole)) {
            return List.of();
        }

        List<PushSubscription> result = new ArrayList<>();
        for (Map.Entry<Long, UserProjection> entry : userProjectionByUserId.entrySet()) {
            UserProjection projection = entry.getValue();
            if (projection == null || !projection.active() || !normalizedRole.equals(projection.role())) {
                continue;
            }

            Map<String, PushSubscription> subscriptions = subscriptionsByUserId.get(entry.getKey());
            if (subscriptions == null || subscriptions.isEmpty()) {
                continue;
            }

            result.addAll(subscriptions.values());
        }

        if (result.isEmpty()) {
            return authPushSubscriptionClient.fetchByRole(normalizedRole);
        }

        return result;
    }

    private void hydrateUserSubscriptions(Long userId) {
        List<PushSubscription> subscriptions = authPushSubscriptionClient.fetchByUserId(userId);
        if (subscriptions.isEmpty()) {
            return;
        }

        ConcurrentMap<String, PushSubscription> projectionMap = subscriptionsByUserId.computeIfAbsent(
                userId,
                ignored -> new ConcurrentHashMap<>());

        for (PushSubscription subscription : subscriptions) {
            if (subscription == null || !hasText(subscription.getEndpoint())) {
                continue;
            }

            projectionMap.put(subscription.getEndpoint(), subscription);
            userIdByEndpoint.put(subscription.getEndpoint(), userId);
        }
    }

    private void removeEndpointFromUser(Long userId, String endpoint) {
        ConcurrentMap<String, PushSubscription> subscriptions = subscriptionsByUserId.get(userId);
        if (subscriptions == null) {
            return;
        }

        subscriptions.remove(endpoint);
        if (subscriptions.isEmpty()) {
            subscriptionsByUserId.remove(userId, subscriptions);
        }
    }

    private String normalizeRole(String role) {
        if (!hasText(role)) {
            return null;
        }
        return role.trim().toUpperCase(Locale.ROOT);
    }

    private record UserProjection(String role, boolean active) {
    }
}

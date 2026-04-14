package com.exam_bank.notification_service.service;

import static org.springframework.util.StringUtils.hasText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.exam_bank.notification_service.dto.PushSubscription;

@Service
public class AuthPushSubscriptionClient {

    private static final Logger log = LoggerFactory.getLogger(AuthPushSubscriptionClient.class);

    private final RestClient restClient;
    private final String internalToken;

    public AuthPushSubscriptionClient(
            @Value("${auth.service.base-url:http://localhost:8080}") String authServiceBaseUrl,
            @Value("${notification.internal-token:}") String internalToken) {
        this.restClient = RestClient.create(trimTrailingSlash(authServiceBaseUrl));
        this.internalToken = internalToken;
    }

    public List<PushSubscription> fetchByUserId(Long userId) {
        if (userId == null || userId <= 0 || !hasText(internalToken)) {
            return List.of();
        }

        try {
            AuthPushSubscriptionDto[] response = restClient.get()
                    .uri("/api/v1/auth/push-subscription/user/{userId}", userId)
                    .header("X-Internal-Token", internalToken)
                    .retrieve()
                    .body(AuthPushSubscriptionDto[].class);
            return toPushSubscriptions(response);
        } catch (RestClientResponseException exception) {
            HttpStatusCode statusCode = exception.getStatusCode();
            log.warn("Auth push-subscription fetch by user failed userId={} status={} message={}",
                    userId,
                    statusCode,
                    exception.getStatusText());
            return List.of();
        } catch (RestClientException exception) {
            log.warn("Auth push-subscription fetch by user failed userId={}: {}",
                    userId,
                    exception.getMessage());
            return List.of();
        }
    }

    public List<PushSubscription> fetchByRole(String role) {
        if (!hasText(role) || !hasText(internalToken)) {
            return List.of();
        }

        String normalizedRole = role.trim().toUpperCase(Locale.ROOT);
        try {
            AuthPushSubscriptionDto[] response = restClient.get()
                    .uri("/api/v1/auth/push-subscription/role/{role}", normalizedRole)
                    .header("X-Internal-Token", internalToken)
                    .retrieve()
                    .body(AuthPushSubscriptionDto[].class);
            return toPushSubscriptions(response);
        } catch (RestClientResponseException exception) {
            HttpStatusCode statusCode = exception.getStatusCode();
            log.warn("Auth push-subscription fetch by role failed role={} status={} message={}",
                    normalizedRole,
                    statusCode,
                    exception.getStatusText());
            return List.of();
        } catch (RestClientException exception) {
            log.warn("Auth push-subscription fetch by role failed role={}: {}",
                    normalizedRole,
                    exception.getMessage());
            return List.of();
        }
    }

    private List<PushSubscription> toPushSubscriptions(AuthPushSubscriptionDto[] payloads) {
        if (payloads == null || payloads.length == 0) {
            return List.of();
        }

        List<PushSubscription> subscriptions = new ArrayList<>();
        for (AuthPushSubscriptionDto payload : payloads) {
            if (payload == null || !hasText(payload.endpoint())) {
                continue;
            }

            PushSubscription pushSubscription = new PushSubscription();
            pushSubscription.setEndpoint(payload.endpoint());
            pushSubscription.setP256dh(payload.p256dh());
            pushSubscription.setAuth(payload.auth());
            subscriptions.add(pushSubscription);
        }
        return subscriptions;
    }

    private String trimTrailingSlash(String baseUrl) {
        if (!hasText(baseUrl)) {
            return "http://localhost:8080";
        }

        String trimmed = baseUrl.trim();
        if (trimmed.endsWith("/")) {
            return trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private record AuthPushSubscriptionDto(String endpoint, String p256dh, String auth) {
    }
}
package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_contract.dto.AdminAlertMessage;
import com.exam_bank.notification_contract.dto.PushSubscription;
import nl.martijndwars.webpush.PushService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WebPushConsumer Unit Tests")
class WebPushConsumerTest {

        @Mock
        private PushService pushService;

        @Mock
        private RestTemplate restTemplate;

        private WebPushConsumer consumer;

        @BeforeEach
        void setUp() {
                consumer = new WebPushConsumer(pushService, restTemplate);
                ReflectionTestUtils.setField(consumer, "authServiceBaseUrl", "http://auth.internal");
                ReflectionTestUtils.setField(consumer, "internalToken", "internal-secret");
        }

        @Test
        @DisplayName("handleAdminAlert routes to deduplicated positive targetUserIds")
        void handleAdminAlertRoutesToTargetUserIds() {
                PushSubscription subscription = sampleSubscription();
                mockSubscriptionLookup(subscription);

                AdminAlertMessage message = new AdminAlertMessage();
                message.setType("QUESTION_REPORT");
                message.setTitle("Moderation needed");
                message.setBody("A question has multiple reports");
                message.setUrl("/contributor/reports");
                message.setMetadata(Map.of(
                                "targetUserId", "15",
                                "targetUserIds", Arrays.asList(15, "9", "abc", -1, null, "9")));

                consumer.handleAdminAlert(message);

                ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
                @SuppressWarnings("rawtypes")
                ArgumentCaptor<HttpEntity> entityCaptor = ArgumentCaptor.forClass(HttpEntity.class);

                verify(restTemplate, times(2)).exchange(
                                urlCaptor.capture(),
                                eq(HttpMethod.GET),
                                entityCaptor.capture(),
                                ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());

                assertThat(urlCaptor.getAllValues())
                                .anyMatch(url -> url.endsWith("/api/v1/auth/push-subscription/user/15"));
                assertThat(urlCaptor.getAllValues())
                                .anyMatch(url -> url.endsWith("/api/v1/auth/push-subscription/user/9"));
                assertThat(entityCaptor.getAllValues())
                                .allSatisfy(entity -> assertThat(entity.getHeaders().getFirst("X-Internal-Token"))
                                                .isEqualTo("internal-secret"));
        }

        @Test
        @DisplayName("handleAdminAlert falls back to role routing when targetUserIds are absent")
        void handleAdminAlertFallsBackToRoleRouting() {
                PushSubscription subscription = sampleSubscription();
                mockSubscriptionLookup(subscription);

                AdminAlertMessage message = new AdminAlertMessage();
                message.setType("SYSTEM");
                message.setTitle("System notice");
                message.setBody("Please review updates");
                message.setTargetRoles(List.of("admin", "contributor"));
                message.setMetadata(Map.of());

                consumer.handleAdminAlert(message);

                ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
                verify(restTemplate, times(2)).exchange(
                                urlCaptor.capture(),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());

                assertThat(urlCaptor.getAllValues())
                                .anyMatch(url -> url.endsWith("/api/v1/auth/push-subscription/role/ADMIN"));
                assertThat(urlCaptor.getAllValues())
                                .anyMatch(url -> url.endsWith("/api/v1/auth/push-subscription/role/CONTRIBUTOR"));
        }

        @Test
        @DisplayName("handleAdminAlert skips delivery when message has no target users and no roles")
        void handleAdminAlertSkipsWhenNoTargets() {
                AdminAlertMessage message = new AdminAlertMessage();
                message.setType("SYSTEM");
                message.setTitle("Notice");
                message.setBody("No recipients");
                message.setTargetRoles(List.of());
                message.setMetadata(Map.of("unknown", "value"));

                consumer.handleAdminAlert(message);

                verify(restTemplate, never()).exchange(
                                anyString(),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());
        }

        private void mockSubscriptionLookup(PushSubscription subscription) {
                when(restTemplate.exchange(
                                anyString(),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any()))
                                .thenReturn(ResponseEntity.ok(List.of(subscription)));
        }

        private PushSubscription sampleSubscription() {
                PushSubscription sub = new PushSubscription();
                sub.setEndpoint("https://push.example.com/subscription/1234567890");
                sub.setP256dh("BElY1A2mMsl9sv2sR9rUWY7G1y2iOe8pI7nN9Qk7U7g");
                sub.setAuth("dGVzdEF1dGg");
                return sub;
        }
}

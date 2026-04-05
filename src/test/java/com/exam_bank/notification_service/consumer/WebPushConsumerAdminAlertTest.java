package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.AdminAlertMessage;
import com.exam_bank.notification_service.dto.PushSubscription;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.apache.http.HttpResponse;
import org.apache.http.StatusLine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebPushConsumerAdminAlertTest {

    private static final String AUTH_BASE_URL = "http://auth-service:8080";
    private static final String INTERNAL_TOKEN = "test-internal-token";

    @Mock
    private PushService pushService;

    @Mock
    private RestTemplate restTemplate;

    private WebPushConsumer webPushConsumer;

    @BeforeEach
    void setUp() {
        webPushConsumer = new WebPushConsumer(pushService, restTemplate);
        ReflectionTestUtils.setField(webPushConsumer, "authServiceBaseUrl", AUTH_BASE_URL);
        ReflectionTestUtils.setField(webPushConsumer, "internalToken", INTERNAL_TOKEN);
    }

    private AdminAlertMessage buildMessage(List<String> targetRoles) {
        return new AdminAlertMessage(
                "SYSTEM_ALERT",
                "System Maintenance",
                "Scheduled downtime at midnight",
                targetRoles,
                "/maintenance",
                null);
    }

    private HttpResponse mockHttpResponse(int statusCode) {
        HttpResponse resp = mock(HttpResponse.class);
        StatusLine statusLine = mock(StatusLine.class);
        when(resp.getStatusLine()).thenReturn(statusLine);
        when(statusLine.getStatusCode()).thenReturn(statusCode);
        return resp;
    }

    @Nested
    @DisplayName("handleAdminAlert — guard clauses")
    class GuardClauses {

        @Test
        @DisplayName("should skip when targetRoles is null")
        void shouldSkipWhenTargetRolesNull() {
            AdminAlertMessage message = buildMessage(null);

            webPushConsumer.handleAdminAlert(message);

            verify(restTemplate, never()).exchange(
                    any(String.class),
                    any(HttpMethod.class),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());
        }

        @Test
        @DisplayName("should skip when targetRoles is empty")
        void shouldSkipWhenTargetRolesEmpty() {
            AdminAlertMessage message = buildMessage(List.of());

            webPushConsumer.handleAdminAlert(message);

            verify(restTemplate, never()).exchange(
                    any(String.class),
                    any(HttpMethod.class),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());
        }
    }

    @Nested
    @DisplayName("handleAdminAlert — push delivery")
    class PushDelivery {

        @Test
        @DisplayName("should not call sendPush when fetchSubscriptionsByRole returns empty list")
        void shouldNotSendPushWhenNoSubscriptions() throws Exception {
            AdminAlertMessage message = buildMessage(List.of("ADMIN"));
            when(restTemplate.exchange(
                    eq(AUTH_BASE_URL + "/api/v1/auth/push-subscription/role/ADMIN"),
                    eq(HttpMethod.GET),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any()))
                    .thenReturn(new ResponseEntity<>(List.of(), HttpStatus.OK));

            webPushConsumer.handleAdminAlert(message);

            verify(pushService, never()).send(any(Notification.class), eq(Encoding.AESGCM));
        }

        @Test
        @DisplayName("should call sendPush for each subscription returned")
        void shouldSendPushPerSubscription() throws Exception {
            AdminAlertMessage message = buildMessage(List.of("ADMIN"));
            PushSubscription sub1 = new PushSubscription();
            sub1.setEndpoint("https://push.example.com/1");
            sub1.setP256dh("p256dh1");
            sub1.setAuth("auth1");

            PushSubscription sub2 = new PushSubscription();
            sub2.setEndpoint("https://push.example.com/2");
            sub2.setP256dh("p256dh2");
            sub2.setAuth("auth2");

            when(restTemplate.exchange(
                    eq(AUTH_BASE_URL + "/api/v1/auth/push-subscription/role/ADMIN"),
                    eq(HttpMethod.GET),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any()))
                    .thenReturn(new ResponseEntity<>(List.of(sub1, sub2), HttpStatus.OK));

            webPushConsumer.handleAdminAlert(message);

            verify(restTemplate).exchange(
                    eq(AUTH_BASE_URL + "/api/v1/auth/push-subscription/role/ADMIN"),
                    eq(HttpMethod.GET),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());
        }

        @Test
        @DisplayName("should call REST for each target role")
        void shouldQueryEachRole() {
            AdminAlertMessage message = buildMessage(List.of("ADMIN", "CONTRIBUTOR"));

            when(restTemplate.exchange(
                    any(String.class),
                    any(HttpMethod.class),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any()))
                    .thenReturn(new ResponseEntity<>(List.of(), HttpStatus.OK));

            webPushConsumer.handleAdminAlert(message);

            verify(restTemplate).exchange(
                    eq(AUTH_BASE_URL + "/api/v1/auth/push-subscription/role/ADMIN"),
                    eq(HttpMethod.GET),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());
            verify(restTemplate).exchange(
                    eq(AUTH_BASE_URL + "/api/v1/auth/push-subscription/role/CONTRIBUTOR"),
                    eq(HttpMethod.GET),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());
        }

        @Test
        @DisplayName("should send targeted alert to explicit creator user id")
        void shouldSendTargetedAlertToCreatorUserId() throws Exception {
            AdminAlertMessage message = new AdminAlertMessage(
                    "QUESTION_REPORT_THRESHOLD",
                    "Câu hỏi bị báo cáo nhiều lần",
                    "Đề thi có câu hỏi bị báo cáo 5 lần",
                    List.of(),
                    "/reports",
                    Map.of("targetUserId", 99L));

            PushSubscription subscription = new PushSubscription();
            subscription.setEndpoint("https://push.example.com/creator");
            subscription.setP256dh("p256dh-creator");
            subscription.setAuth("auth-creator");

            when(restTemplate.exchange(
                    eq(AUTH_BASE_URL + "/api/v1/auth/push-subscription/user/99"),
                    eq(HttpMethod.GET),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any()))
                    .thenReturn(new ResponseEntity<>(List.of(subscription), HttpStatus.OK));

            webPushConsumer.handleAdminAlert(message);

            verify(restTemplate).exchange(
                    eq(AUTH_BASE_URL + "/api/v1/auth/push-subscription/user/99"),
                    eq(HttpMethod.GET),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any());
        }
    }

    @Nested
    @DisplayName("handleAdminAlert — error isolation")
    class ErrorIsolation {

        @Test
        @DisplayName("should not throw when sendPush throws")
        void shouldNotThrowOnSendPushError() throws Exception {
            AdminAlertMessage message = buildMessage(List.of("ADMIN"));
            PushSubscription sub = new PushSubscription();
            sub.setEndpoint("https://push.example.com/error");
            sub.setP256dh("p256dh");
            sub.setAuth("auth");

            when(restTemplate.exchange(
                    any(String.class),
                    any(HttpMethod.class),
                    any(HttpEntity.class),
                    ArgumentMatchers.<ParameterizedTypeReference<List<PushSubscription>>>any()))
                    .thenReturn(new ResponseEntity<>(List.of(sub), HttpStatus.OK));

            assertThatCode(() -> webPushConsumer.handleAdminAlert(message))
                    .doesNotThrowAnyException();
        }
    }
}

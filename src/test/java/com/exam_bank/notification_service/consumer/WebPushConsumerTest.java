package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.AdminAlertMessage;
import com.exam_bank.notification_service.dto.PushSubscription;
import com.exam_bank.notification_service.service.PushSubscriptionProjectionService;
import nl.martijndwars.webpush.PushService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WebPushConsumer Unit Tests")
class WebPushConsumerTest {

        @Mock
        private PushService pushService;

        @Mock
        private PushSubscriptionProjectionService projectionService;

        @Test
        @DisplayName("handleAdminAlert routes to deduplicated positive targetUserIds")
        void handleAdminAlertRoutesToTargetUserIds() {
                WebPushConsumer consumer = new WebPushConsumer(pushService, projectionService);
                PushSubscription subscription = sampleSubscription();
                when(projectionService.getSubscriptionsByUserId(15L)).thenReturn(List.of(subscription));
                when(projectionService.getSubscriptionsByUserId(9L)).thenReturn(List.of(subscription));

                AdminAlertMessage message = new AdminAlertMessage();
                message.setType("QUESTION_REPORT");
                message.setTitle("Moderation needed");
                message.setBody("A question has multiple reports");
                message.setUrl("/contributor/reports");
                message.setMetadata(Map.of(
                                "targetUserId", "15",
                                "targetUserIds", Arrays.asList(15, "9", "abc", -1, null, "9")));

                consumer.handleAdminAlert(message);

                verify(projectionService).getSubscriptionsByUserId(15L);
                verify(projectionService).getSubscriptionsByUserId(9L);
        }

        @Test
        @DisplayName("handleAdminAlert falls back to role routing when targetUserIds are absent")
        void handleAdminAlertFallsBackToRoleRouting() {
                WebPushConsumer consumer = new WebPushConsumer(pushService, projectionService);
                PushSubscription subscription = sampleSubscription();
                when(projectionService.getSubscriptionsByRole("ADMIN")).thenReturn(List.of(subscription));
                when(projectionService.getSubscriptionsByRole("CONTRIBUTOR")).thenReturn(List.of(subscription));

                AdminAlertMessage message = new AdminAlertMessage();
                message.setType("SYSTEM");
                message.setTitle("System notice");
                message.setBody("Please review updates");
                message.setTargetRoles(List.of("admin", "contributor"));
                message.setMetadata(Map.of());

                consumer.handleAdminAlert(message);

                verify(projectionService).getSubscriptionsByRole("ADMIN");
                verify(projectionService).getSubscriptionsByRole("CONTRIBUTOR");
        }

        @Test
        @DisplayName("handleAdminAlert skips delivery when message has no target users and no roles")
        void handleAdminAlertSkipsWhenNoTargets() {
                WebPushConsumer consumer = new WebPushConsumer(pushService, projectionService);
                AdminAlertMessage message = new AdminAlertMessage();
                message.setType("SYSTEM");
                message.setTitle("Notice");
                message.setBody("No recipients");
                message.setTargetRoles(List.of());
                message.setMetadata(Map.of("unknown", "value"));

                consumer.handleAdminAlert(message);

                verify(projectionService, never()).getSubscriptionsByUserId(org.mockito.ArgumentMatchers.anyLong());
                verify(projectionService, never()).getSubscriptionsByRole(org.mockito.ArgumentMatchers.anyString());
        }

        @Test
        @DisplayName("handleAdminAlert supports ACHIEVEMENT_UNLOCKED payload composition")
        void handleAdminAlertSupportsAchievementUnlockedType() {
                WebPushConsumer consumer = new WebPushConsumer(pushService, projectionService);
                PushSubscription subscription = sampleSubscription();
                when(projectionService.getSubscriptionsByUserId(21L)).thenReturn(List.of(subscription));

                AdminAlertMessage message = new AdminAlertMessage();
                message.setType("ACHIEVEMENT_UNLOCKED");
                message.setMetadata(Map.of(
                                "targetUserId", 21,
                                "achievementNames", List.of("Giữ nhịp học", "Phong độ cao")));

                consumer.handleAdminAlert(message);

                verify(projectionService).getSubscriptionsByUserId(21L);
                verify(projectionService, never()).getSubscriptionsByRole(org.mockito.ArgumentMatchers.anyString());
        }

        @Test
        @DisplayName("handleAdminAlert supports STREAK_QUALIFIED payload composition")
        void handleAdminAlertSupportsStreakQualifiedType() {
                WebPushConsumer consumer = new WebPushConsumer(pushService, projectionService);
                PushSubscription subscription = sampleSubscription();
                when(projectionService.getSubscriptionsByUserId(33L)).thenReturn(List.of(subscription));

                AdminAlertMessage message = new AdminAlertMessage();
                message.setType("STREAK_QUALIFIED");
                message.setMetadata(Map.of(
                                "targetUserId", "33",
                                "streakDays", 5,
                                "todayStudyMinutes", 45));

                consumer.handleAdminAlert(message);

                verify(projectionService).getSubscriptionsByUserId(33L);
                verify(projectionService, never()).getSubscriptionsByRole(org.mockito.ArgumentMatchers.anyString());
        }

        private PushSubscription sampleSubscription() {
                PushSubscription sub = new PushSubscription();
                sub.setEndpoint("https://push.example.com/subscription/1234567890");
                sub.setP256dh("BElY1A2mMsl9sv2sR9rUWY7G1y2iOe8pI7nN9Qk7U7g");
                sub.setAuth("dGVzdEF1dGg");
                return sub;
        }
}

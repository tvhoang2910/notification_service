package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.PushSubscriptionSyncMessage;
import com.exam_bank.notification_service.dto.UserProfileSyncMessage;
import com.exam_bank.notification_service.service.PushSubscriptionProjectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthProjectionConsumer {

    private final PushSubscriptionProjectionService projectionService;

    @RabbitListener(queues = "${auth.events.user-profile-sync.queue:notification-service.auth-user-profile-sync.queue}", containerFactory = "rabbitListenerContainerFactory")
    public void onUserProfileSync(UserProfileSyncMessage message) {
        projectionService.applyUserProfileSync(message);
        if (message != null && message.getUserId() != null) {
            log.debug("Applied user-profile projection userId={}", message.getUserId());
        }
    }

    @RabbitListener(queues = "${auth.events.push-subscription-sync.queue:notification-service.auth-push-subscription-sync.queue}", containerFactory = "rabbitListenerContainerFactory")
    public void onPushSubscriptionSync(PushSubscriptionSyncMessage message) {
        projectionService.applyPushSubscriptionSync(message);
        if (message != null && message.getUserId() != null) {
            log.debug("Applied push-subscription projection userId={} endpointHash={}",
                    message.getUserId(),
                    message.getEndpoint() == null ? "***"
                            : message.getEndpoint().substring(0, Math.min(18, message.getEndpoint().length())));
        }
    }
}

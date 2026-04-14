package com.exam_bank.notification_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.exam_bank.notification_service.dto.PushSubscription;
import com.exam_bank.notification_service.dto.UserProfileSyncMessage;

@ExtendWith(MockitoExtension.class)
@DisplayName("PushSubscriptionProjectionService Unit Tests")
class PushSubscriptionProjectionServiceTest {

    @Mock
    private AuthPushSubscriptionClient authPushSubscriptionClient;

    private PushSubscriptionProjectionService service;

    @BeforeEach
    void setUp() {
        service = new PushSubscriptionProjectionService(authPushSubscriptionClient);
    }

    @Test
    @DisplayName("getSubscriptionsByUserId hydrates from auth fallback when cache is empty")
    void getSubscriptionsByUserIdHydratesFromFallback() {
        PushSubscription subscription = subscription("https://push.example.com/a", "p256", "auth");
        when(authPushSubscriptionClient.fetchByUserId(7L)).thenReturn(List.of(subscription));

        List<PushSubscription> firstRead = service.getSubscriptionsByUserId(7L);
        List<PushSubscription> secondRead = service.getSubscriptionsByUserId(7L);

        assertThat(firstRead).hasSize(1);
        assertThat(firstRead.getFirst().getEndpoint()).isEqualTo("https://push.example.com/a");
        assertThat(secondRead).hasSize(1);
        verify(authPushSubscriptionClient, times(1)).fetchByUserId(7L);
    }

    @Test
    @DisplayName("getSubscriptionsByUserId skips fallback for inactive projected users")
    void getSubscriptionsByUserIdSkipsFallbackWhenUserInactive() {
        UserProfileSyncMessage inactiveUser = new UserProfileSyncMessage();
        inactiveUser.setUserId(9L);
        inactiveUser.setActive(false);
        inactiveUser.setRole("USER");
        service.applyUserProfileSync(inactiveUser);

        List<PushSubscription> subscriptions = service.getSubscriptionsByUserId(9L);

        assertThat(subscriptions).isEmpty();
        verify(authPushSubscriptionClient, never()).fetchByUserId(9L);
    }

    @Test
    @DisplayName("getSubscriptionsByRole uses auth fallback when projection has no role subscriptions")
    void getSubscriptionsByRoleUsesFallbackWhenEmpty() {
        PushSubscription subscription = subscription("https://push.example.com/admin", "p256b", "authb");
        when(authPushSubscriptionClient.fetchByRole("ADMIN")).thenReturn(List.of(subscription));

        List<PushSubscription> subscriptions = service.getSubscriptionsByRole("admin");

        assertThat(subscriptions).hasSize(1);
        assertThat(subscriptions.getFirst().getEndpoint()).isEqualTo("https://push.example.com/admin");
        verify(authPushSubscriptionClient).fetchByRole("ADMIN");
    }

    private PushSubscription subscription(String endpoint, String p256dh, String auth) {
        PushSubscription subscription = new PushSubscription();
        subscription.setEndpoint(endpoint);
        subscription.setP256dh(p256dh);
        subscription.setAuth(auth);
        return subscription;
    }
}

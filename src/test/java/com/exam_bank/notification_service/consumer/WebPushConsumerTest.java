package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.PushSubscription;
import com.exam_bank.notification_service.dto.SubscriptionReviewRequestedMessage;
import com.exam_bank.notification_service.dto.SubscriptionReviewedMessage;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.util.List;
import java.security.Security;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebPushConsumerTest {

        private static final String TEST_P256DH = generateValidP256dh();
        private static final String TEST_AUTH = generateValidAuthSecret();

        @Mock
        private PushService pushService;

        @Mock
        private RestTemplate restTemplate;

        private WebPushConsumer consumer;

        private static String generateValidP256dh() {
                try {
                        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
                        generator.initialize(new ECGenParameterSpec("secp256r1"));
                        KeyPair keyPair = generator.generateKeyPair();
                        ECPublicKey publicKey = (ECPublicKey) keyPair.getPublic();

                        byte[] x = toUnsignedFixed(publicKey.getW().getAffineX(), 32);
                        byte[] y = toUnsignedFixed(publicKey.getW().getAffineY(), 32);

                        byte[] uncompressed = new byte[65];
                        uncompressed[0] = 0x04;
                        System.arraycopy(x, 0, uncompressed, 1, 32);
                        System.arraycopy(y, 0, uncompressed, 33, 32);

                        return Base64.getUrlEncoder().withoutPadding().encodeToString(uncompressed);
                } catch (Exception exception) {
                        throw new IllegalStateException("Unable to generate valid test p256dh key", exception);
                }
        }

        private static String generateValidAuthSecret() {
                byte[] secret = new byte[16];
                new SecureRandom().nextBytes(secret);
                return Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        }

        private static byte[] toUnsignedFixed(BigInteger value, int expectedSize) {
                byte[] raw = value.toByteArray();
                byte[] normalized = new byte[expectedSize];
                int copyLength = Math.min(raw.length, expectedSize);
                int srcPos = Math.max(0, raw.length - expectedSize);
                int destPos = expectedSize - copyLength;
                System.arraycopy(raw, srcPos, normalized, destPos, copyLength);
                return normalized;
        }

        @BeforeEach
        void setUp() {
                if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
                        Security.addProvider(new BouncyCastleProvider());
                }
                consumer = new WebPushConsumer(pushService, restTemplate);
                ReflectionTestUtils.setField(consumer, "authServiceBaseUrl", "http://localhost:8080");
                ReflectionTestUtils.setField(consumer, "internalToken", "change-me-secret");
        }

        // ── handleReviewRequested() ─────────────────────────────────────

        @SuppressWarnings({ "unchecked", "rawtypes" })
        @Test
        void handleReviewRequested_shouldSendPush_whenSubscriptionsExist() throws Exception {
                // given
                SubscriptionReviewRequestedMessage message = new SubscriptionReviewRequestedMessage();
                message.setSubscriptionId(1L);
                message.setReviewerUserId(10L);
                message.setUserFullName("Nguyen Van A");
                message.setPlanName("Premium 6 thang");

                PushSubscription sub = new PushSubscription();
                sub.setEndpoint("https://push.example.com/dev1");
                sub.setP256dh(TEST_P256DH);
                sub.setAuth(TEST_AUTH);

                ResponseEntity<List<PushSubscription>> mockResponse = new ResponseEntity<>(List.of(sub), HttpStatus.OK);
                when(restTemplate.exchange(
                                anyString(),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                any(ParameterizedTypeReference.class)))
                                .thenReturn((ResponseEntity) mockResponse);

                // when
                consumer.handleReviewRequested(message);

                // then — Mockito returns null by default (Object return type); verify call
                // happened
                verify(pushService).send(any(Notification.class), eq(Encoding.AESGCM));
                verify(restTemplate).exchange(
                                eq("http://localhost:8080/api/v1/auth/push-subscription/user/10"),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                any(ParameterizedTypeReference.class));
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        @Test
        void handleReviewRequested_shouldDoNothing_whenNoSubscriptions() throws Exception {
                // given
                SubscriptionReviewRequestedMessage message = new SubscriptionReviewRequestedMessage();
                message.setSubscriptionId(1L);
                message.setReviewerUserId(10L);
                message.setUserFullName("Nguyen Van A");
                message.setPlanName("Premium 6 thang");

                ResponseEntity<List<PushSubscription>> emptyResponse = new ResponseEntity<>(List.of(), HttpStatus.OK);
                when(restTemplate.exchange(
                                anyString(),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                any(ParameterizedTypeReference.class)))
                                .thenReturn((ResponseEntity) emptyResponse);

                // when
                consumer.handleReviewRequested(message);

                // then — fetch succeeded but returned empty list → no push sent
                verify(pushService, never()).send(any(Notification.class), any(Encoding.class));
        }

        @Test
        void handleReviewRequested_shouldRejectAndNotRequeue_whenReviewerUserIdIsNull() {
                // given
                SubscriptionReviewRequestedMessage message = new SubscriptionReviewRequestedMessage();
                message.setSubscriptionId(1L);
                message.setReviewerUserId(null);

                // when/then
                assertThatThrownBy(() -> consumer.handleReviewRequested(message))
                                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                                .hasMessage("Invalid webpush review-requested payload");
        }

        @Test
        void handleReviewRequested_shouldRejectAndNotRequeue_whenMessageIsNull() {
                // when/then — null message triggers the null-check guard
                assertThatThrownBy(() -> consumer.handleReviewRequested(null))
                                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                                .hasMessage("Invalid webpush review-requested payload");
        }

        @SuppressWarnings("unchecked")
        @Test
        void handleReviewRequested_shouldHandleRestTemplateException_gracefully() throws Exception {
                // given
                SubscriptionReviewRequestedMessage message = new SubscriptionReviewRequestedMessage();
                message.setSubscriptionId(1L);
                message.setReviewerUserId(10L);
                message.setUserFullName("Nguyen Van A");
                message.setPlanName("Premium 6 thang");

                when(restTemplate.exchange(
                                anyString(),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                any(ParameterizedTypeReference.class)))
                                .thenThrow(new RuntimeException("Connection refused"));

                // when — fetchSubscriptions catches the exception and returns empty list
                consumer.handleReviewRequested(message);

                // then — no push sent; exception is swallowed
                verify(pushService, never()).send(any(Notification.class), any(Encoding.class));
        }

        // ── handleReviewed() ───────────────────────────────────────────

        @SuppressWarnings({ "unchecked", "rawtypes" })
        @Test
        void handleReviewed_shouldSendPush_whenSubscriptionsExist() throws Exception {
                // given
                SubscriptionReviewedMessage message = new SubscriptionReviewedMessage();
                message.setSubscriptionId(1L);
                message.setSubscriberUserId(20L);
                message.setDecision("APPROVED");
                message.setPlanName("Premium 12 thang");

                PushSubscription sub = new PushSubscription();
                sub.setEndpoint("https://push.example.com/user1");
                sub.setP256dh(TEST_P256DH);
                sub.setAuth(TEST_AUTH);

                ResponseEntity<List<PushSubscription>> mockResponse = new ResponseEntity<>(List.of(sub), HttpStatus.OK);
                when(restTemplate.exchange(
                                anyString(),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                any(ParameterizedTypeReference.class)))
                                .thenReturn((ResponseEntity) mockResponse);

                // when
                consumer.handleReviewed(message);

                // then — Mockito returns null by default (Object return type); verify call
                // happened
                verify(pushService).send(any(Notification.class), eq(Encoding.AESGCM));
        }

        @Test
        void handleReviewed_shouldRejectAndNotRequeue_whenSubscriberUserIdIsNull() {
                // given
                SubscriptionReviewedMessage message = new SubscriptionReviewedMessage();
                message.setSubscriptionId(1L);
                message.setSubscriberUserId(null);

                // when/then
                assertThatThrownBy(() -> consumer.handleReviewed(message))
                                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                                .hasMessage("Invalid webpush reviewed payload");
        }

        @Test
        void handleReviewed_shouldRejectAndNotRequeue_whenMessageIsNull() {
                // when/then — null message triggers the null-check guard
                assertThatThrownBy(() -> consumer.handleReviewed(null))
                                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                                .hasMessage("Invalid webpush reviewed payload");
        }

        @SuppressWarnings("unchecked")
        @Test
        void handleReviewed_shouldHandleRestTemplateException_gracefully() throws Exception {
                // given
                SubscriptionReviewedMessage message = new SubscriptionReviewedMessage();
                message.setSubscriptionId(1L);
                message.setSubscriberUserId(20L);
                message.setDecision("REJECTED");
                message.setPlanName("Premium 12 thang");

                when(restTemplate.exchange(
                                anyString(),
                                eq(HttpMethod.GET),
                                any(HttpEntity.class),
                                any(ParameterizedTypeReference.class)))
                                .thenThrow(new RuntimeException("Connection refused"));

                // when — fetchSubscriptions catches the exception and returns empty list
                consumer.handleReviewed(message);

                // then — no push sent; exception is swallowed
                verify(pushService, never()).send(any(Notification.class), any(Encoding.class));
        }
}

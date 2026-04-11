# Notification Service (exam_bank)

Tai lieu nay mo ta module notification_service theo source code hien tai.

## 1. Tong quan

Notification Service la event-driven worker phu trach gui thong bao:

- Gui email OTP.
- Gui email account locked/unlocked.
- Gui email subscription review requested/reviewed.
- Gui web push cho reviewer/user/admin theo event.

Module nay khong cung cap REST API nghiep vu chinh. Luong xu ly tap trung vao RabbitMQ consumer.

Port mac dinh:

- 8081

## 2. Tech stack

- Java 21
- Spring Boot 4.0.3
- Spring AMQP (RabbitMQ)
- Spring Mail
- Web Push (nl.martijndwars:web-push)
- RestTemplate de goi auth_service internal APIs
- Maven Wrapper (mvnw/mvnw.cmd)

## 3. Runtime requirements

Bat buoc:

- RabbitMQ
- SMTP server (local MailHog/Mailpit hoac Gmail SMTP)
- JDK 21

Can cho web push full-flow:

- auth_service dang chay va expose internal endpoints push subscription
- VAPID public/private key hop le

## 4. Chay local

### 4.1 Environment variables (bo quan trong)

```bash
PORT=8081

RABBITMQ_HOST=localhost
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=guest
RABBITMQ_PASSWORD=guest
RABBITMQ_VHOST=/

NOTIFICATION_EXCHANGE=notification.events
NOTIFICATION_LISTENER_AUTO_STARTUP=true

NOTIFICATION_EMAIL_QUEUE=notification-service.email-queue
NOTIFICATION_EMAIL_DL_EXCHANGE=notification.events.dlx
NOTIFICATION_EMAIL_DL_QUEUE=notification-service.email-dlq

SPRING_MAIL_HOST=localhost
SPRING_MAIL_PORT=1025
SPRING_MAIL_USERNAME=
SPRING_MAIL_PASSWORD=
SPRING_MAIL_SMTP_AUTH=false
SPRING_MAIL_SMTP_STARTTLS_ENABLE=false
NOTIFICATION_EMAIL_FROM=noreply@example.com

VAPID_PUBLIC_KEY=<public-vapid-key>
VAPID_PRIVATE_KEY=<private-vapid-key>
NOTIFICATION_INTERNAL_TOKEN=change-me-secret
AUTH_SERVICE_BASE_URL=http://localhost:8080
```

Luu y:

- Day la bo bien toi thieu de run local. Day du routing-key/queue/DLQ variable da co san trong application.properties.
- NOTIFICATION_INTERNAL_TOKEN phai trung voi token phia auth_service dang yeu cau o internal endpoints.

### 4.2 Run service

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

Build package:

```powershell
.\mvnw.cmd clean package
```

Run tests:

```powershell
.\mvnw.cmd test
```

## 5. Queue topology

### 5.1 Main exchanges

- notification.events (topic, main exchange)
- notification.events.dlx (topic, dead-letter exchange)

### 5.2 Email routing

- notification.send.email.otp -> notification-service.email-queue
- notification.send.email.account-locked -> notification-service.account-locked-queue
- notification.send.email.account-unlocked -> notification-service.account-unlocked-queue
- notification.send.email.subscription-review-requested -> notification-service.subscription-review-queue
- notification.send.email.subscription-reviewed -> notification-service.subscription-reviewed-queue

Moi queue email chinh deu co DLQ qua notification.events.dlx voi dead-letter routing key rieng.

### 5.3 Web push routing

- notification.send.webpush.subscription-review-requested -> notification-service.webpush-subscription-review-queue
- notification.send.webpush.subscription-reviewed -> notification-service.webpush-subscription-reviewed-queue
- notification.send.admin.alert -> notification-service.admin-alert-queue

## 6. Consumers va payloads

### 6.1 Email consumers

- EmailOtpConsumer
  - Queue: ${auth.notification.email-queue}
  - Payload: EmailOtpMessage
- AccountLockedConsumer
  - Queue: ${auth.notification.email-account-locked-queue}
  - Payload: AccountLockedMessage
- AccountUnlockedConsumer
  - Queue: ${auth.notification.email-account-unlocked-queue}
  - Payload: AccountUnlockedMessage
- SubscriptionReviewRequestedConsumer
  - Queue: ${auth.notification.email-subscription-review-queue}
  - Payload: SubscriptionReviewRequestedMessage
- SubscriptionReviewedConsumer
  - Queue: ${auth.notification.email-subscription-reviewed-queue}
  - Payload: SubscriptionReviewedMessage

Rule loi SMTP:

- Neu send mail fail (MailSendException), consumer nem AmqpRejectAndDontRequeueException de message ve DLQ.

### 6.2 Web push consumer

- WebPushConsumer consume:
  - ${auth.notification.web-push-subscription-review-queue}
  - ${auth.notification.web-push-subscription-reviewed-queue}
  - ${auth.notification.admin-alert-queue}

Noi bo consumer se:

- Doc push subscription projection cache local da duoc dong bo tu auth.events.
- Gui web-push qua PushService (VAPID).

## 7. Auth service integration

Notification service khong con goi internal HTTP endpoint cua auth_service.

Projection dong bo tu auth.events qua AuthProjectionConsumer:

- UserProfileSyncMessage
- PushSubscriptionSyncMessage

WebPushConsumer chi query PushSubscriptionProjectionService trong cung service.

Ghi chu migration:

- Internal endpoint cu cua auth da duoc danh dau DEPRECATED va co sunset date.

## 8. SMTP va VAPID ghi chu

- Local dev mac dinh dang tro toi localhost:1025 (MailHog/Mailpit).
- Neu dung Gmail SMTP, can bat SMTP auth + STARTTLS va set SPRING_MAIL_USERNAME/PASSWORD.
- VAPID key mac dinh trong properties chi la placeholder; nen set lai qua env trong moi truong that.

## 9. Test scope hien co

Module dang co test cho:

- EmailOtpConsumerTest
- SubscriptionReviewedConsumerTest
- WebPushConsumerTest
- NotificationInfrastructureIntegrationTest

Luu y:

- NotificationInfrastructureIntegrationTest co su dung Testcontainers.

## 10. Source references

Cac file can doc nhanh:

- src/main/resources/application.properties
- src/main/java/com/exam_bank/notification_service/config/RabbitMQConfig.java
- src/main/java/com/exam_bank/notification_service/config/WebPushConfig.java
- src/main/java/com/exam_bank/notification_service/service/EmailOtpMailService.java
- src/main/java/com/exam_bank/notification_service/consumer/EmailOtpConsumer.java
- src/main/java/com/exam_bank/notification_service/consumer/WebPushConsumer.java

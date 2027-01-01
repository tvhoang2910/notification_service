# Notification Service (Exam Bank)

Event-driven notification worker for the Exam Bank platform. It consumes messages from RabbitMQ to send transactional emails (OTP verification, account lock/unlock, subscription review updates) and delivers VAPID web push notifications using a local projection synced from `auth.events`.

Status: Active course and portfolio project. Part of the Exam Bank multi-service suite alongside [auth_service](https://github.com/tvhoang2910/auth_service), [exam_service](https://github.com/tvhoang2910/exam_service), [study_service](https://github.com/tvhoang2910/study_service), [community_service](https://github.com/tvhoang2910/community_service), and [Exam Web](https://github.com/tvhoang2910/Chuyen_de_cong_nghe_Japan).

Default port: `8081`

## Architecture notes

This service does not expose business REST endpoints. All work arrives through RabbitMQ queues, and each main email queue routes failed messages to a dedicated dead-letter queue on `notification.events.dlx` (for example, `MailSendException` throws `AmqpRejectAndDontRequeueException`).

Instead of calling deprecated internal HTTP endpoints on `auth_service`, `AuthProjectionConsumer` listens to `auth.events` (`UserProfileSyncMessage` and `PushSubscriptionSyncMessage`) and stores push subscriptions locally for `WebPushConsumer`.

## Tech stack

- Java 21, Spring Boot 4.0.3, Maven Wrapper (`mvnw` / `mvnw.cmd`)
- Spring AMQP (RabbitMQ)
- Spring Mail (SMTP)
- Web Push (`nl.martijndwars:web-push`)
- JUnit 5 and Testcontainers

## Prerequisites

- JDK 21
- RabbitMQ
- SMTP server (MailHog or Mailpit on `localhost:1025` for local development, or Gmail SMTP with STARTTLS)
- VAPID public/private key pair (for web push delivery)

## Run locally

Configure the minimum environment variables below (full queue and DLQ properties are defined in `application.properties`):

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
NOTIFICATION_INTERNAL_TOKEN=<shared-internal-token>
AUTH_SERVICE_BASE_URL=http://localhost:8080
```

Start the service:

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```

Build and run tests:

```bash
./mvnw clean package
./mvnw test
```

## RabbitMQ topology

Main topic exchanges: `notification.events` and `notification.events.dlx`.

### Email routes

- `notification.send.email.otp` -> `notification-service.email-queue` (`EmailOtpConsumer`)
- `notification.send.email.account-locked` -> `notification-service.account-locked-queue` (`AccountLockedConsumer`)
- `notification.send.email.account-unlocked` -> `notification-service.account-unlocked-queue` (`AccountUnlockedConsumer`)
- `notification.send.email.subscription-review-requested` -> `notification-service.subscription-review-queue` (`SubscriptionReviewRequestedConsumer`)
- `notification.send.email.subscription-reviewed` -> `notification-service.subscription-reviewed-queue` (`SubscriptionReviewedConsumer`)

### Web push routes (`WebPushConsumer`)

- `notification.send.webpush.subscription-review-requested` -> `notification-service.webpush-subscription-review-queue`
- `notification.send.webpush.subscription-reviewed` -> `notification-service.webpush-subscription-reviewed-queue`
- `notification.send.admin.alert` -> `notification-service.admin-alert-queue`

## Tests

- `EmailOtpConsumerTest`
- `SubscriptionReviewedConsumerTest`
- `WebPushConsumerTest`
- `NotificationInfrastructureIntegrationTest` (uses Testcontainers)

## Key source files

- `src/main/resources/application.properties`
- `src/main/java/com/exam_bank/notification_service/config/RabbitMQConfig.java`
- `src/main/java/com/exam_bank/notification_service/config/WebPushConfig.java`
- `src/main/java/com/exam_bank/notification_service/service/EmailOtpMailService.java`
- `src/main/java/com/exam_bank/notification_service/consumer/EmailOtpConsumer.java`
- `src/main/java/com/exam_bank/notification_service/consumer/WebPushConsumer.java`

## License

MIT. See [LICENSE](LICENSE).

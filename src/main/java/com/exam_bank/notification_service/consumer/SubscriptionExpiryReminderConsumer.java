package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.SubscriptionExpiryReminderMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class SubscriptionExpiryReminderConsumer {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionExpiryReminderConsumer.class);
    private final EmailOtpMailService emailOtpMailService;

    public SubscriptionExpiryReminderConsumer(EmailOtpMailService emailOtpMailService) {
        this.emailOtpMailService = emailOtpMailService;
    }

    @RabbitListener(queues = "${auth.notification.email-subscription-expiry-reminder-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void consumeSubscriptionExpiryReminder(SubscriptionExpiryReminderMessage message) {
        if (message == null
                || message.getSubscriptionId() == null
                || !StringUtils.hasText(message.getUserEmail())
                || !StringUtils.hasText(message.getExpiresAt())) {
            throw new AmqpRejectAndDontRequeueException("Invalid subscription-expiry-reminder payload");
        }

        try {
            emailOtpMailService.sendSubscriptionExpiryReminderEmail(
                    message.getUserEmail(),
                    message.getUserFullName(),
                    message.getSubscriptionId(),
                    message.getPlanName(),
                    message.getPurchasedPrice(),
                    message.getExpiresAt(),
                    message.getRemindedAt());
            log.info("Queued subscription-expiry-reminder email delivery to {}", message.getUserEmail());
        } catch (MailSendException exception) {
            throw new AmqpRejectAndDontRequeueException("SMTP send failed, routed to DLQ", exception);
        }
    }
}

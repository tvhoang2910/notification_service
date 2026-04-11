package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_contract.dto.SubscriptionReviewedMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class SubscriptionReviewedConsumer {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionReviewedConsumer.class);
    private final EmailOtpMailService emailOtpMailService;

    public SubscriptionReviewedConsumer(EmailOtpMailService emailOtpMailService) {
        this.emailOtpMailService = emailOtpMailService;
    }

    @RabbitListener(queues = "${auth.notification.email-subscription-reviewed-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void consumeSubscriptionReviewed(SubscriptionReviewedMessage message) {
        if (message == null
                || message.getSubscriptionId() == null
                || !StringUtils.hasText(message.getUserEmail())
                || !StringUtils.hasText(message.getDecision())) {
            throw new AmqpRejectAndDontRequeueException("Invalid subscription-reviewed payload");
        }

        try {
            emailOtpMailService.sendSubscriptionReviewedEmail(
                    message.getUserEmail(),
                    message.getUserFullName(),
                    message.getSubscriptionId(),
                    message.getPlanName(),
                    message.getPurchasedPrice(),
                    message.getDecision(),
                    message.getReviewedBy(),
                    message.getReviewNote(),
                    message.getReviewedAt());
            log.info("Queued subscription-reviewed email delivery to {}", message.getUserEmail());
        } catch (MailSendException exception) {
            throw new AmqpRejectAndDontRequeueException("SMTP send failed, routed to DLQ", exception);
        }
    }
}

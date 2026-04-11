package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_contract.dto.SubscriptionReviewRequestedMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class SubscriptionReviewRequestedConsumer {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionReviewRequestedConsumer.class);
    private final EmailOtpMailService emailOtpMailService;

    public SubscriptionReviewRequestedConsumer(EmailOtpMailService emailOtpMailService) {
        this.emailOtpMailService = emailOtpMailService;
    }

    @RabbitListener(queues = "${auth.notification.email-subscription-review-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void consumeSubscriptionReviewRequested(SubscriptionReviewRequestedMessage message) {
        if (message == null
                || !StringUtils.hasText(message.getReviewerEmail())
                || !StringUtils.hasText(message.getPlanName())
                || message.getSubscriptionId() == null) {
            throw new AmqpRejectAndDontRequeueException("Invalid subscription-review-requested payload");
        }

        try {
            emailOtpMailService.sendSubscriptionReviewRequestedEmail(
                    message.getReviewerEmail(),
                    message.getReviewerFullName(),
                    message.getSubscriptionId(),
                    message.getUserFullName(),
                    message.getUserEmail(),
                    message.getPlanName(),
                    message.getPurchasedPrice(),
                    message.getTransactionRef(),
                    message.getBillImageUrl(),
                    message.getSubmittedAt());
            log.info("Queued subscription-review-requested email delivery to {}", message.getReviewerEmail());
        } catch (MailSendException ex) {
            throw new AmqpRejectAndDontRequeueException("SMTP send failed, routed to DLQ", ex);
        }
    }
}


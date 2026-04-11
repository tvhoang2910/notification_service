package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_contract.dto.AccountUnlockedMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class AccountUnlockedConsumer {

    private static final Logger log = LoggerFactory.getLogger(AccountUnlockedConsumer.class);
    private final EmailOtpMailService emailOtpMailService;

    public AccountUnlockedConsumer(EmailOtpMailService emailOtpMailService) {
        this.emailOtpMailService = emailOtpMailService;
    }

    @RabbitListener(queues = "${auth.notification.email-account-unlocked-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void consumeAccountUnlocked(AccountUnlockedMessage message) {
        if (message == null
                || !StringUtils.hasText(message.getEmail())
                || !StringUtils.hasText(message.getReason())) {
            throw new AmqpRejectAndDontRequeueException("Invalid account-unlocked message payload");
        }

        try {
            emailOtpMailService.sendAccountUnlockedEmail(
                    message.getEmail(),
                    message.getFullName(),
                    message.getReason(),
                    message.getChangedBy(),
                    message.getChangedAt());
            log.info("Queued account-unlocked email delivery to {}", message.getEmail());
        } catch (MailSendException ex) {
            throw new AmqpRejectAndDontRequeueException("SMTP send failed, routed to DLQ", ex);
        }
    }
}


package com.exam_bank.notification_service.consumer;

import com.exam_bank.notification_service.dto.EmailOtpMessage;
import com.exam_bank.notification_service.service.EmailOtpMailService;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class EmailOtpConsumer {

    private static final Logger log = LoggerFactory.getLogger(EmailOtpConsumer.class);
    private final EmailOtpMailService emailOtpMailService;

    public EmailOtpConsumer(EmailOtpMailService emailOtpMailService) {
        this.emailOtpMailService = emailOtpMailService;
    }

    @RabbitListener(queues = "${auth.notification.email-queue}", containerFactory = "rabbitListenerContainerFactory")
    public void consumeEmailOtp(EmailOtpMessage message) {
        if (message == null
                || !StringUtils.hasText(message.getEmail())
                || !StringUtils.hasText(message.getOtp())) {
            throw new AmqpRejectAndDontRequeueException("Invalid OTP message payload");
        }

        try {
            emailOtpMailService.sendOtpEmail(message.getEmail(), message.getOtp());
            log.info("Queued OTP email delivery to {}", message.getEmail());
        } catch (MailSendException ex) {
            throw new AmqpRejectAndDontRequeueException("SMTP send failed, routed to DLQ", ex);
        }
    }
}

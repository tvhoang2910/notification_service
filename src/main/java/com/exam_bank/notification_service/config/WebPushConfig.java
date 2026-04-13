package com.exam_bank.notification_service.config;

import nl.martijndwars.webpush.PushService;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.security.Security;

import static org.springframework.util.StringUtils.hasText;

@Configuration
public class WebPushConfig {

    private static final Logger log = LoggerFactory.getLogger(WebPushConfig.class);

    @Value("${notification.vapid.public-key}")
    private String vapidPublicKey;

    @Value("${notification.vapid.private-key}")
    private String vapidPrivateKey;

    @Value("${notification.vapid.subject:}")
    private String vapidSubject;

    @Value("${notification.email.from:}")
    private String fallbackEmailFrom;

    @Bean
    @ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText('${notification.vapid.public-key:}') and T(org.springframework.util.StringUtils).hasText('${notification.vapid.private-key:}')")
    public PushService pushService() throws Exception {
        ensureBouncyCastleProvider();
        return new PushService(vapidPublicKey, vapidPrivateKey, resolveVapidSubject());
    }

    private String resolveVapidSubject() {
        String candidate = hasText(vapidSubject) ? vapidSubject.trim() : fallbackEmailFrom;
        if (!hasText(candidate)) {
            return "mailto:noreply@exam-bank.com";
        }

        String normalized = candidate.trim();
        String lowered = normalized.toLowerCase(Locale.ROOT);
        if (lowered.startsWith("mailto:") || lowered.startsWith("https://")) {
            return normalized;
        }

        if (normalized.contains("@")) {
            String converted = "mailto:" + normalized;
            log.info("Converted notification subject to VAPID mailto URI: {}", converted);
            return converted;
        }

        log.warn("Invalid notification.vapid.subject='{}', fallback to default mailto URI", normalized);
        return "mailto:noreply@exam-bank.com";
    }

    private void ensureBouncyCastleProvider() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

}
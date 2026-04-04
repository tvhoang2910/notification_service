package com.exam_bank.notification_service.config;

import nl.martijndwars.webpush.PushService;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.security.Security;

@Configuration
public class WebPushConfig {

    @Value("${notification.vapid.public-key}")
    private String vapidPublicKey;

    @Value("${notification.vapid.private-key}")
    private String vapidPrivateKey;

    @Value("${notification.email.from:mailto:noreply@exam-bank.com}")
    private String vapidSubject;

    @Bean
    public PushService pushService() throws Exception {
        ensureBouncyCastleProvider();
        return new PushService(vapidPublicKey, vapidPrivateKey, vapidSubject);
    }

    private void ensureBouncyCastleProvider() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
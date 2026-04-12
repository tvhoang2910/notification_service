package com.exam_bank.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMQConfig {

    private static final String X_DEAD_LETTER_EXCHANGE = "x-dead-letter-exchange";
    private static final String X_DEAD_LETTER_ROUTING_KEY = "x-dead-letter-routing-key";

    @Value("${auth.notification.exchange}")
    private String notificationExchange;

    @Value("${auth.notification.email-otp-routing-key}")
    private String emailOtpRoutingKey;

    @Value("${auth.notification.email-account-locked-routing-key}")
    private String emailAccountLockedRoutingKey;

    @Value("${auth.notification.email-account-unlocked-routing-key}")
    private String emailAccountUnlockedRoutingKey;

    @Value("${auth.notification.email-subscription-review-routing-key}")
    private String emailSubscriptionReviewRoutingKey;

    @Value("${auth.notification.email-subscription-reviewed-routing-key}")
    private String emailSubscriptionReviewedRoutingKey;

    @Value("${auth.notification.email-subscription-expiry-reminder-routing-key}")
    private String emailSubscriptionExpiryReminderRoutingKey;

    @Value("${auth.notification.email-queue}")
    private String emailQueue;

    @Value("${auth.notification.email-account-locked-queue}")
    private String emailAccountLockedQueue;

    @Value("${auth.notification.email-account-unlocked-queue}")
    private String emailAccountUnlockedQueue;

    @Value("${auth.notification.email-subscription-review-queue}")
    private String emailSubscriptionReviewQueue;

    @Value("${auth.notification.email-subscription-reviewed-queue}")
    private String emailSubscriptionReviewedQueue;

    @Value("${auth.notification.email-subscription-expiry-reminder-queue}")
    private String emailSubscriptionExpiryReminderQueue;

    @Value("${auth.notification.email-dead-letter-exchange}")
    private String emailDeadLetterExchange;

    @Value("${auth.notification.email-dead-letter-routing-key}")
    private String emailDeadLetterRoutingKey;

    @Value("${auth.notification.email-account-locked-dead-letter-routing-key}")
    private String emailAccountLockedDeadLetterRoutingKey;

    @Value("${auth.notification.email-account-unlocked-dead-letter-routing-key}")
    private String emailAccountUnlockedDeadLetterRoutingKey;

    @Value("${auth.notification.email-subscription-review-dead-letter-routing-key}")
    private String emailSubscriptionReviewDeadLetterRoutingKey;

    @Value("${auth.notification.email-subscription-reviewed-dead-letter-routing-key}")
    private String emailSubscriptionReviewedDeadLetterRoutingKey;

    @Value("${auth.notification.email-subscription-expiry-reminder-dead-letter-routing-key}")
    private String emailSubscriptionExpiryReminderDeadLetterRoutingKey;

    @Value("${auth.notification.email-dead-letter-queue}")
    private String emailDeadLetterQueue;

    @Value("${auth.notification.email-account-locked-dead-letter-queue}")
    private String emailAccountLockedDeadLetterQueue;

    @Value("${auth.notification.email-account-unlocked-dead-letter-queue}")
    private String emailAccountUnlockedDeadLetterQueue;

    @Value("${auth.notification.email-subscription-review-dead-letter-queue}")
    private String emailSubscriptionReviewDeadLetterQueue;

    @Value("${auth.notification.email-subscription-reviewed-dead-letter-queue}")
    private String emailSubscriptionReviewedDeadLetterQueue;

    @Value("${auth.notification.email-subscription-expiry-reminder-dead-letter-queue}")
    private String emailSubscriptionExpiryReminderDeadLetterQueue;

    @Value("${auth.notification.listener.auto-startup:true}")
    private boolean listenerAutoStartup;

    @Value("${auth.notification.web-push-subscription-review-routing-key}")
    private String webPushSubscriptionReviewRoutingKey;

    @Value("${auth.notification.web-push-subscription-reviewed-routing-key}")
    private String webPushSubscriptionReviewedRoutingKey;

    @Value("${auth.notification.web-push-subscription-expiry-reminder-routing-key}")
    private String webPushSubscriptionExpiryReminderRoutingKey;

    @Value("${auth.notification.web-push-subscription-review-queue}")
    private String webPushSubscriptionReviewQueue;

    @Value("${auth.notification.web-push-subscription-reviewed-queue}")
    private String webPushSubscriptionReviewedQueue;

    @Value("${auth.notification.web-push-subscription-expiry-reminder-queue}")
    private String webPushSubscriptionExpiryReminderQueue;

    @Value("${auth.notification.admin-alert-routing-key}")
    private String adminAlertRoutingKey;

    @Value("${auth.notification.admin-alert-queue}")
    private String adminAlertQueue;

    @Value("${auth.events.exchange}")
    private String authEventsExchange;

    @Value("${auth.events.user-profile-sync-routing-key}")
    private String authUserProfileSyncRoutingKey;

    @Value("${auth.events.user-profile-sync.queue}")
    private String authUserProfileSyncQueue;

    @Value("${auth.events.push-subscription-sync-routing-key}")
    private String authPushSubscriptionSyncRoutingKey;

    @Value("${auth.events.push-subscription-sync.queue}")
    private String authPushSubscriptionSyncQueue;

    @Bean
    public TopicExchange notificationTopicExchange() {
        return new TopicExchange(notificationExchange, true, false);
    }

    @Bean
    public TopicExchange authEventsTopicExchange() {
        return new TopicExchange(authEventsExchange, true, false);
    }

    @Bean
    public TopicExchange emailDeadLetterTopicExchange() {
        return new TopicExchange(emailDeadLetterExchange, true, false);
    }

    @Bean
    public Queue emailOtpQueue() {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put(X_DEAD_LETTER_EXCHANGE, emailDeadLetterExchange);
        arguments.put(X_DEAD_LETTER_ROUTING_KEY, emailDeadLetterRoutingKey);
        return new Queue(emailQueue, true, false, false, arguments);
    }

    @Bean
    public Queue emailOtpDeadLetterQueue() {
        return new Queue(emailDeadLetterQueue, true);
    }

    @Bean
    public Queue accountLockedQueue() {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put(X_DEAD_LETTER_EXCHANGE, emailDeadLetterExchange);
        arguments.put(X_DEAD_LETTER_ROUTING_KEY, emailAccountLockedDeadLetterRoutingKey);
        return new Queue(emailAccountLockedQueue, true, false, false, arguments);
    }

    @Bean
    public Queue accountUnlockedQueue() {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put(X_DEAD_LETTER_EXCHANGE, emailDeadLetterExchange);
        arguments.put(X_DEAD_LETTER_ROUTING_KEY, emailAccountUnlockedDeadLetterRoutingKey);
        return new Queue(emailAccountUnlockedQueue, true, false, false, arguments);
    }

    @Bean
    public Queue subscriptionReviewQueue() {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put(X_DEAD_LETTER_EXCHANGE, emailDeadLetterExchange);
        arguments.put(X_DEAD_LETTER_ROUTING_KEY, emailSubscriptionReviewDeadLetterRoutingKey);
        return new Queue(emailSubscriptionReviewQueue, true, false, false, arguments);
    }

    @Bean
    public Queue subscriptionReviewedQueue() {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put(X_DEAD_LETTER_EXCHANGE, emailDeadLetterExchange);
        arguments.put(X_DEAD_LETTER_ROUTING_KEY, emailSubscriptionReviewedDeadLetterRoutingKey);
        return new Queue(emailSubscriptionReviewedQueue, true, false, false, arguments);
    }

    @Bean
    public Queue subscriptionExpiryReminderQueue() {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put(X_DEAD_LETTER_EXCHANGE, emailDeadLetterExchange);
        arguments.put(X_DEAD_LETTER_ROUTING_KEY, emailSubscriptionExpiryReminderDeadLetterRoutingKey);
        return new Queue(emailSubscriptionExpiryReminderQueue, true, false, false, arguments);
    }

    @Bean
    public Queue accountLockedDeadLetterQueue() {
        return new Queue(emailAccountLockedDeadLetterQueue, true);
    }

    @Bean
    public Queue accountUnlockedDeadLetterQueue() {
        return new Queue(emailAccountUnlockedDeadLetterQueue, true);
    }

    @Bean
    public Queue subscriptionReviewDeadLetterQueue() {
        return new Queue(emailSubscriptionReviewDeadLetterQueue, true);
    }

    @Bean
    public Queue subscriptionReviewedDeadLetterQueue() {
        return new Queue(emailSubscriptionReviewedDeadLetterQueue, true);
    }

    @Bean
    public Queue subscriptionExpiryReminderDeadLetterQueue() {
        return new Queue(emailSubscriptionExpiryReminderDeadLetterQueue, true);
    }

    @Bean
    public Binding emailOtpBinding(Queue emailOtpQueue, TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(emailOtpQueue)
                .to(notificationTopicExchange)
                .with(emailOtpRoutingKey);
    }

    @Bean
    public Binding emailOtpDeadLetterBinding(Queue emailOtpDeadLetterQueue,
            TopicExchange emailDeadLetterTopicExchange) {
        return BindingBuilder.bind(emailOtpDeadLetterQueue)
                .to(emailDeadLetterTopicExchange)
                .with(emailDeadLetterRoutingKey);
    }

    @Bean
    public Binding accountLockedBinding(Queue accountLockedQueue, TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(accountLockedQueue)
                .to(notificationTopicExchange)
                .with(emailAccountLockedRoutingKey);
    }

    @Bean
    public Binding accountUnlockedBinding(Queue accountUnlockedQueue, TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(accountUnlockedQueue)
                .to(notificationTopicExchange)
                .with(emailAccountUnlockedRoutingKey);
    }

    @Bean
    public Binding subscriptionReviewBinding(Queue subscriptionReviewQueue, TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(subscriptionReviewQueue)
                .to(notificationTopicExchange)
                .with(emailSubscriptionReviewRoutingKey);
    }

    @Bean
    public Binding subscriptionReviewedBinding(Queue subscriptionReviewedQueue,
            TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(subscriptionReviewedQueue)
                .to(notificationTopicExchange)
                .with(emailSubscriptionReviewedRoutingKey);
    }

    @Bean
    public Binding subscriptionExpiryReminderBinding(Queue subscriptionExpiryReminderQueue,
            TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(subscriptionExpiryReminderQueue)
                .to(notificationTopicExchange)
                .with(emailSubscriptionExpiryReminderRoutingKey);
    }

    @Bean
    public Binding accountLockedDeadLetterBinding(Queue accountLockedDeadLetterQueue,
            TopicExchange emailDeadLetterTopicExchange) {
        return BindingBuilder.bind(accountLockedDeadLetterQueue)
                .to(emailDeadLetterTopicExchange)
                .with(emailAccountLockedDeadLetterRoutingKey);
    }

    @Bean
    public Binding accountUnlockedDeadLetterBinding(Queue accountUnlockedDeadLetterQueue,
            TopicExchange emailDeadLetterTopicExchange) {
        return BindingBuilder.bind(accountUnlockedDeadLetterQueue)
                .to(emailDeadLetterTopicExchange)
                .with(emailAccountUnlockedDeadLetterRoutingKey);
    }

    @Bean
    public Binding subscriptionReviewDeadLetterBinding(Queue subscriptionReviewDeadLetterQueue,
            TopicExchange emailDeadLetterTopicExchange) {
        return BindingBuilder.bind(subscriptionReviewDeadLetterQueue)
                .to(emailDeadLetterTopicExchange)
                .with(emailSubscriptionReviewDeadLetterRoutingKey);
    }

    @Bean
    public Binding subscriptionReviewedDeadLetterBinding(Queue subscriptionReviewedDeadLetterQueue,
            TopicExchange emailDeadLetterTopicExchange) {
        return BindingBuilder.bind(subscriptionReviewedDeadLetterQueue)
                .to(emailDeadLetterTopicExchange)
                .with(emailSubscriptionReviewedDeadLetterRoutingKey);
    }

    @Bean
    public Binding subscriptionExpiryReminderDeadLetterBinding(Queue subscriptionExpiryReminderDeadLetterQueue,
            TopicExchange emailDeadLetterTopicExchange) {
        return BindingBuilder.bind(subscriptionExpiryReminderDeadLetterQueue)
                .to(emailDeadLetterTopicExchange)
                .with(emailSubscriptionExpiryReminderDeadLetterRoutingKey);
    }

    @Bean
    public Queue webPushReviewQueue() {
        return new Queue(webPushSubscriptionReviewQueue, true);
    }

    @Bean
    public Queue webPushReviewedQueue() {
        return new Queue(webPushSubscriptionReviewedQueue, true);
    }

    @Bean
    public Queue webPushExpiryReminderQueue() {
        return new Queue(webPushSubscriptionExpiryReminderQueue, true);
    }

    @Bean
    public Binding webPushSubscriptionReviewBinding(
            Queue webPushReviewQueue,
            TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(webPushReviewQueue)
                .to(notificationTopicExchange)
                .with(webPushSubscriptionReviewRoutingKey);
    }

    @Bean
    public Binding webPushSubscriptionReviewedBinding(
            Queue webPushReviewedQueue,
            TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(webPushReviewedQueue)
                .to(notificationTopicExchange)
                .with(webPushSubscriptionReviewedRoutingKey);
    }

    @Bean
    public Binding webPushSubscriptionExpiryReminderBinding(
            Queue webPushExpiryReminderQueue,
            TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(webPushExpiryReminderQueue)
                .to(notificationTopicExchange)
                .with(webPushSubscriptionExpiryReminderRoutingKey);
    }

    @Bean
    public Queue adminAlertQueue() {
        return new Queue(adminAlertQueue, true);
    }

    @Bean
    public Binding adminAlertBinding(Queue adminAlertQueue, TopicExchange notificationTopicExchange) {
        return BindingBuilder.bind(adminAlertQueue)
                .to(notificationTopicExchange)
                .with(adminAlertRoutingKey);
    }

    @Bean
    public Queue authUserProfileSyncQueue() {
        return new Queue(authUserProfileSyncQueue, true);
    }

    @Bean
    public Queue authPushSubscriptionSyncQueue() {
        return new Queue(authPushSubscriptionSyncQueue, true);
    }

    @Bean
    public Binding authUserProfileSyncBinding(
            Queue authUserProfileSyncQueue,
            TopicExchange authEventsTopicExchange) {
        return BindingBuilder.bind(authUserProfileSyncQueue)
                .to(authEventsTopicExchange)
                .with(authUserProfileSyncRoutingKey);
    }

    @Bean
    public Binding authPushSubscriptionSyncBinding(
            Queue authPushSubscriptionSyncQueue,
            TopicExchange authEventsTopicExchange) {
        return BindingBuilder.bind(authPushSubscriptionSyncQueue)
                .to(authEventsTopicExchange)
                .with(authPushSubscriptionSyncRoutingKey);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            MessageConverter jacksonMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jacksonMessageConverter);
        factory.setDefaultRequeueRejected(true);
        factory.setPrefetchCount(1);
        factory.setAutoStartup(listenerAutoStartup);
        return factory;
    }
}

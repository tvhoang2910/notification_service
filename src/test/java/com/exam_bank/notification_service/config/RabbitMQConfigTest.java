package com.exam_bank.notification_service.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RabbitMQConfigTest {

    @Test
    void shouldCreateDurableExchangeQueueAndBinding() {
        RabbitMQConfig config = new RabbitMQConfigTestBuilder()
                .withExchange("notification.events")
                .withRoutingKey("notification.send.email.otp")
                .withAccountLockedRoutingKey("notification.send.email.account-locked")
                .withAccountUnlockedRoutingKey("notification.send.email.account-unlocked")
                .withQueue("notification-service.email-queue")
                .withAccountLockedQueue("notification-service.account-locked-queue")
                .withAccountUnlockedQueue("notification-service.account-unlocked-queue")
                .withDeadLetterExchange("notification.events.dlx")
                .withDeadLetterRoutingKey("notification.send.email.otp.dlq")
                .withDeadLetterQueue("notification-service.email-dlq")
                .withAccountLockedDeadLetterRoutingKey("notification.send.email.account-locked.dlq")
                .withAccountLockedDeadLetterQueue("notification-service.account-locked-dlq")
                .withAccountUnlockedDeadLetterRoutingKey("notification.send.email.account-unlocked.dlq")
                .withAccountUnlockedDeadLetterQueue("notification-service.account-unlocked-dlq")
                .build();

        TopicExchange exchange = config.notificationTopicExchange();
        TopicExchange deadLetterExchange = config.emailDeadLetterTopicExchange();
        Queue queue = config.emailOtpQueue();
        Queue accountLockedQueue = config.accountLockedQueue();
        Queue accountUnlockedQueue = config.accountUnlockedQueue();
        Queue deadLetterQueue = config.emailOtpDeadLetterQueue();
        Queue accountLockedDeadLetterQueue = config.accountLockedDeadLetterQueue();
        Queue accountUnlockedDeadLetterQueue = config.accountUnlockedDeadLetterQueue();
        Binding binding = config.emailOtpBinding(queue, exchange);
        Binding accountLockedBinding = config.accountLockedBinding(accountLockedQueue, exchange);
        Binding accountUnlockedBinding = config.accountUnlockedBinding(accountUnlockedQueue, exchange);
        Binding deadLetterBinding = config.emailOtpDeadLetterBinding(deadLetterQueue, deadLetterExchange);
        Binding accountLockedDeadLetterBinding = config.accountLockedDeadLetterBinding(accountLockedDeadLetterQueue,
                deadLetterExchange);
        Binding accountUnlockedDeadLetterBinding = config.accountUnlockedDeadLetterBinding(
                accountUnlockedDeadLetterQueue,
                deadLetterExchange);

        assertThat(exchange.getName()).isEqualTo("notification.events");
        assertThat(exchange.isDurable()).isTrue();
        assertThat(deadLetterExchange.getName()).isEqualTo("notification.events.dlx");
        assertThat(deadLetterExchange.isDurable()).isTrue();
        assertThat(queue.getName()).isEqualTo("notification-service.email-queue");
        assertThat(queue.isDurable()).isTrue();
        assertThat(queue.getArguments()).containsEntry("x-dead-letter-exchange", "notification.events.dlx");
        assertThat(queue.getArguments()).containsEntry("x-dead-letter-routing-key", "notification.send.email.otp.dlq");
        assertThat(accountLockedQueue.getName()).isEqualTo("notification-service.account-locked-queue");
        assertThat(accountLockedQueue.isDurable()).isTrue();
        assertThat(accountLockedQueue.getArguments()).containsEntry("x-dead-letter-exchange",
                "notification.events.dlx");
        assertThat(accountLockedQueue.getArguments()).containsEntry("x-dead-letter-routing-key",
                "notification.send.email.account-locked.dlq");
        assertThat(accountUnlockedQueue.getName()).isEqualTo("notification-service.account-unlocked-queue");
        assertThat(accountUnlockedQueue.isDurable()).isTrue();
        assertThat(accountUnlockedQueue.getArguments()).containsEntry("x-dead-letter-exchange",
                "notification.events.dlx");
        assertThat(accountUnlockedQueue.getArguments()).containsEntry("x-dead-letter-routing-key",
                "notification.send.email.account-unlocked.dlq");
        assertThat(deadLetterQueue.getName()).isEqualTo("notification-service.email-dlq");
        assertThat(deadLetterQueue.isDurable()).isTrue();
        assertThat(accountLockedDeadLetterQueue.getName()).isEqualTo("notification-service.account-locked-dlq");
        assertThat(accountLockedDeadLetterQueue.isDurable()).isTrue();
        assertThat(accountUnlockedDeadLetterQueue.getName()).isEqualTo("notification-service.account-unlocked-dlq");
        assertThat(accountUnlockedDeadLetterQueue.isDurable()).isTrue();
        assertThat(binding.getExchange()).isEqualTo("notification.events");
        assertThat(binding.getRoutingKey()).isEqualTo("notification.send.email.otp");
        assertThat(accountLockedBinding.getExchange()).isEqualTo("notification.events");
        assertThat(accountLockedBinding.getRoutingKey()).isEqualTo("notification.send.email.account-locked");
        assertThat(accountUnlockedBinding.getExchange()).isEqualTo("notification.events");
        assertThat(accountUnlockedBinding.getRoutingKey()).isEqualTo("notification.send.email.account-unlocked");
        assertThat(deadLetterBinding.getExchange()).isEqualTo("notification.events.dlx");
        assertThat(deadLetterBinding.getRoutingKey()).isEqualTo("notification.send.email.otp.dlq");
        assertThat(accountLockedDeadLetterBinding.getExchange()).isEqualTo("notification.events.dlx");
        assertThat(accountLockedDeadLetterBinding.getRoutingKey())
                .isEqualTo("notification.send.email.account-locked.dlq");
        assertThat(accountUnlockedDeadLetterBinding.getExchange()).isEqualTo("notification.events.dlx");
        assertThat(accountUnlockedDeadLetterBinding.getRoutingKey())
                .isEqualTo("notification.send.email.account-unlocked.dlq");
    }

    @Test
    void shouldUseJacksonConverterAndRequeueByDefault() {
        RabbitMQConfig config = new RabbitMQConfigTestBuilder().build();
        ConnectionFactory connectionFactory = mock(ConnectionFactory.class);
        MessageConverter converter = config.jacksonMessageConverter();

        SimpleRabbitListenerContainerFactory factory = config.rabbitListenerContainerFactory(connectionFactory,
                converter);

        assertThat(converter).isInstanceOf(JacksonJsonMessageConverter.class);
        assertThat(readFieldFromHierarchy(factory, "defaultRequeueRejected")).isEqualTo(true);
        assertThat(readFieldFromHierarchy(factory, "prefetchCount")).isEqualTo(1);
        assertThat(readFieldFromHierarchy(factory, "autoStartup")).isEqualTo(true);
    }

    private static class RabbitMQConfigTestBuilder {
        private final RabbitMQConfig config = new RabbitMQConfig();

        RabbitMQConfigTestBuilder withExchange(String exchange) {
            setField("notificationExchange", exchange);
            return this;
        }

        RabbitMQConfigTestBuilder withRoutingKey(String routingKey) {
            setField("emailOtpRoutingKey", routingKey);
            return this;
        }

        RabbitMQConfigTestBuilder withQueue(String queue) {
            setField("emailQueue", queue);
            return this;
        }

        RabbitMQConfigTestBuilder withAccountLockedRoutingKey(String routingKey) {
            setField("emailAccountLockedRoutingKey", routingKey);
            return this;
        }

        RabbitMQConfigTestBuilder withAccountLockedQueue(String queue) {
            setField("emailAccountLockedQueue", queue);
            return this;
        }

        RabbitMQConfigTestBuilder withAccountUnlockedRoutingKey(String routingKey) {
            setField("emailAccountUnlockedRoutingKey", routingKey);
            return this;
        }

        RabbitMQConfigTestBuilder withAccountUnlockedQueue(String queue) {
            setField("emailAccountUnlockedQueue", queue);
            return this;
        }

        RabbitMQConfigTestBuilder withDeadLetterExchange(String exchange) {
            setField("emailDeadLetterExchange", exchange);
            return this;
        }

        RabbitMQConfigTestBuilder withDeadLetterRoutingKey(String routingKey) {
            setField("emailDeadLetterRoutingKey", routingKey);
            return this;
        }

        RabbitMQConfigTestBuilder withDeadLetterQueue(String queue) {
            setField("emailDeadLetterQueue", queue);
            return this;
        }

        RabbitMQConfigTestBuilder withAccountLockedDeadLetterRoutingKey(String routingKey) {
            setField("emailAccountLockedDeadLetterRoutingKey", routingKey);
            return this;
        }

        RabbitMQConfigTestBuilder withAccountLockedDeadLetterQueue(String queue) {
            setField("emailAccountLockedDeadLetterQueue", queue);
            return this;
        }

        RabbitMQConfigTestBuilder withAccountUnlockedDeadLetterRoutingKey(String routingKey) {
            setField("emailAccountUnlockedDeadLetterRoutingKey", routingKey);
            return this;
        }

        RabbitMQConfigTestBuilder withAccountUnlockedDeadLetterQueue(String queue) {
            setField("emailAccountUnlockedDeadLetterQueue", queue);
            return this;
        }

        RabbitMQConfig build() {
            if (readField("notificationExchange") == null) {
                withExchange("notification.events");
            }
            if (readField("emailOtpRoutingKey") == null) {
                withRoutingKey("notification.send.email.otp");
            }
            if (readField("emailAccountLockedRoutingKey") == null) {
                withAccountLockedRoutingKey("notification.send.email.account-locked");
            }
            if (readField("emailQueue") == null) {
                withQueue("notification-service.email-queue");
            }
            if (readField("emailAccountLockedQueue") == null) {
                withAccountLockedQueue("notification-service.account-locked-queue");
            }
            if (readField("emailAccountUnlockedRoutingKey") == null) {
                withAccountUnlockedRoutingKey("notification.send.email.account-unlocked");
            }
            if (readField("emailAccountUnlockedQueue") == null) {
                withAccountUnlockedQueue("notification-service.account-unlocked-queue");
            }
            if (readField("emailDeadLetterExchange") == null) {
                withDeadLetterExchange("notification.events.dlx");
            }
            if (readField("emailDeadLetterRoutingKey") == null) {
                withDeadLetterRoutingKey("notification.send.email.otp.dlq");
            }
            if (readField("emailAccountLockedDeadLetterRoutingKey") == null) {
                withAccountLockedDeadLetterRoutingKey("notification.send.email.account-locked.dlq");
            }
            if (readField("emailAccountUnlockedDeadLetterRoutingKey") == null) {
                withAccountUnlockedDeadLetterRoutingKey("notification.send.email.account-unlocked.dlq");
            }
            if (readField("emailDeadLetterQueue") == null) {
                withDeadLetterQueue("notification-service.email-dlq");
            }
            if (readField("emailAccountLockedDeadLetterQueue") == null) {
                withAccountLockedDeadLetterQueue("notification-service.account-locked-dlq");
            }
            if (readField("emailAccountUnlockedDeadLetterQueue") == null) {
                withAccountUnlockedDeadLetterQueue("notification-service.account-unlocked-dlq");
            }
            setField("listenerAutoStartup", true);
            return config;
        }

        private void setField(String fieldName, Object value) {
            try {
                java.lang.reflect.Field field = RabbitMQConfig.class.getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(config, value);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Failed to set field " + fieldName, e);
            }
        }

        private Object readField(String fieldName) {
            try {
                java.lang.reflect.Field field = RabbitMQConfig.class.getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.get(config);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Failed to read field " + fieldName, e);
            }
        }
    }

    private Object readFieldFromHierarchy(Object target, String fieldName) {
        Class<?> current = target.getClass();
        while (current != null) {
            try {
                java.lang.reflect.Field field = current.getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ex) {
                current = current.getSuperclass();
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("Cannot read field " + fieldName, ex);
            }
        }
        throw new IllegalStateException("Field not found: " + fieldName);
    }
}

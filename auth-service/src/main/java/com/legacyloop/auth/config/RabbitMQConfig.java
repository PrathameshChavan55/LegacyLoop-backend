package com.legacyloop.auth.config;

import com.legacyloop.common.constant.RabbitConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares only what auth-service publishes to or consumes from. Each service declares its
 * own queues; exchanges are idempotent so declaring them twice is harmless.
 *
 * <p>Every queue is bound to the dead-letter exchange, so a message that fails three times
 * lands in {@code <queue>.dlq} instead of looping forever.</p>
 */
@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange userExchange() {
        return new TopicExchange(RabbitConstants.USER_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange paymentExchange() {
        return new TopicExchange(RabbitConstants.PAYMENT_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(RabbitConstants.NOTIFICATION_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(RabbitConstants.DEAD_LETTER_EXCHANGE, true, false);
    }

    // ---------- consumed ----------
    @Bean
    public Queue authPaymentCapturedQueue() {
        return durable(RabbitConstants.Q_AUTH_PAYMENT_CAPTURED);
    }

    @Bean
    public Queue authSubscriptionExpiredQueue() {
        return durable(RabbitConstants.Q_AUTH_SUBSCRIPTION_EXPIRED);
    }

    @Bean
    public Queue authNotificationEmailQueue() {
        return durable(RabbitConstants.Q_NOTIFICATION_EMAIL);
    }

    @Bean
    public Binding paymentCapturedBinding() {
        return BindingBuilder.bind(authPaymentCapturedQueue())
                .to(paymentExchange())
                .with(RabbitConstants.RK_PAYMENT_CAPTURED);
    }

    @Bean
    public Binding subscriptionExpiredBinding() {
        return BindingBuilder.bind(authSubscriptionExpiredQueue())
                .to(paymentExchange())
                .with(RabbitConstants.RK_SUBSCRIPTION_EXPIRED);
    }

    @Bean
    public Binding refundedBinding() {
        return BindingBuilder.bind(authSubscriptionExpiredQueue())
                .to(paymentExchange())
                .with(RabbitConstants.RK_PAYMENT_REFUNDED);
    }

    // ---------- dead letter queues ----------
    @Bean
    public Queue paymentCapturedDlq() {
        return QueueBuilder.durable(RabbitConstants.Q_AUTH_PAYMENT_CAPTURED + RabbitConstants.DLQ_SUFFIX).build();
    }

    @Bean
    public Binding paymentCapturedDlqBinding() {
        return BindingBuilder.bind(paymentCapturedDlq())
                .to(deadLetterExchange())
                .with(RabbitConstants.Q_AUTH_PAYMENT_CAPTURED);
    }

    private Queue durable(String name) {
        return QueueBuilder.durable(name)
                .deadLetterExchange(RabbitConstants.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(name)
                .build();
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        template.setMandatory(true);
        template.setReturnsCallback(returned ->
                org.slf4j.LoggerFactory.getLogger(RabbitMQConfig.class)
                        .error("Message returned, no queue bound for routing key {}: {}",
                                returned.getRoutingKey(), returned.getReplyText()));
        return template;
    }
}

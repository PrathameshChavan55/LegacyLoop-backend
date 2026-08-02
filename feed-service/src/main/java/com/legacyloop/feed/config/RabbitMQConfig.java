package com.legacyloop.feed.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legacyloop.common.constant.RabbitConstants;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Feed only consumes. It is the sink for every notification on the platform. */
@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(RabbitConstants.NOTIFICATION_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange jobExchange() {
        return new TopicExchange(RabbitConstants.JOB_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange aiExchange() {
        return new TopicExchange(RabbitConstants.AI_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(RabbitConstants.DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue feedNotificationQueue() {
        return QueueBuilder.durable(RabbitConstants.Q_FEED_NOTIFICATION)
                .deadLetterExchange(RabbitConstants.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(RabbitConstants.Q_FEED_NOTIFICATION)
                .build();
    }

    @Bean
    public Binding notificationBinding() {
        return BindingBuilder.bind(feedNotificationQueue())
                .to(notificationExchange())
                .with(RabbitConstants.RK_NOTIFICATION_DISPATCH);
    }

    /** Broadcasts published straight onto the job exchange land here too. */
    @Bean
    public Binding jobPostedBinding() {
        return BindingBuilder.bind(feedNotificationQueue())
                .to(jobExchange())
                .with(RabbitConstants.RK_JOB_POSTED);
    }

    @Bean
    public Queue feedNotificationDlq() {
        return QueueBuilder.durable(
                RabbitConstants.Q_FEED_NOTIFICATION + RabbitConstants.DLQ_SUFFIX).build();
    }

    @Bean
    public Binding feedNotificationDlqBinding() {
        return BindingBuilder.bind(feedNotificationDlq())
                .to(deadLetterExchange())
                .with(RabbitConstants.Q_FEED_NOTIFICATION);
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}

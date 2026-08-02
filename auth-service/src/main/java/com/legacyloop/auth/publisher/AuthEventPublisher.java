package com.legacyloop.auth.publisher;

import com.legacyloop.auth.entity.User;
import com.legacyloop.common.constant.RabbitConstants;
import com.legacyloop.common.enums.Role;
import com.legacyloop.common.event.DomainEvent;
import com.legacyloop.common.event.UserPremiumChangedEvent;
import com.legacyloop.common.event.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishUserRegistered(User user) {
        String role = user.getRoles().stream()
                .findFirst()
                .map(r -> r.getName().name())
                .orElse(Role.ROLE_STUDENT.name());

        publish(RabbitConstants.USER_EXCHANGE, RabbitConstants.RK_USER_REGISTERED,
                UserRegisteredEvent.of(user.getId(), user.getEmail(), user.getFullName(), role,
                        user.getPrn(), user.getBatchId(), user.getGraduationYear(), user.getCompanyName()));
    }

    public void publishUserVerified(User user) {
        String role = user.getRoles().stream()
                .findFirst()
                .map(r -> r.getName().name())
                .orElse(Role.ROLE_STUDENT.name());

        publish(RabbitConstants.USER_EXCHANGE, RabbitConstants.RK_USER_VERIFIED,
                UserRegisteredEvent.of(user.getId(), user.getEmail(), user.getFullName(), role,
                        user.getPrn(), user.getBatchId(), user.getGraduationYear(), user.getCompanyName()));
    }

    public void publishPremiumChanged(User user) {
        publish(RabbitConstants.USER_EXCHANGE, RabbitConstants.RK_USER_PREMIUM_CHANGED,
                UserPremiumChangedEvent.of(user.getId(), user.isPremiumActive(), user.getPremiumUntil()));
    }

    private void publish(String exchange, String routingKey, DomainEvent event) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event, message -> {
                message.getMessageProperties().setHeader(RabbitConstants.HEADER_EVENT_ID, event.eventId());
                message.getMessageProperties().setHeader(RabbitConstants.HEADER_EVENT_TYPE, event.eventType());
                message.getMessageProperties().setCorrelationId(event.correlationId());
                return message;
            });
            log.debug("Published {} with key {}", event.eventType(), routingKey);
        } catch (Exception ex) {
            // A broker outage must not fail the user's request. The consequence is a missing
            // downstream profile row, which the reconciliation job in step 12 repairs.
            log.error("Failed to publish {} to {}", event.eventType(), exchange, ex);
        }
    }
}

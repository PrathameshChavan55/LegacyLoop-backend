package com.legacyloop.auth.consumer;

import com.legacyloop.auth.entity.ProcessedEvent;
import com.legacyloop.auth.repository.ProcessedEventRepository;
import com.legacyloop.auth.service.UserService;
import com.legacyloop.common.constant.RabbitConstants;
import com.legacyloop.common.event.PaymentCapturedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Payment-service never touches the auth database. It publishes, we react.
 *
 * <p>Idempotent: RabbitMQ redelivers, and flipping premium twice must be harmless.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final UserService userService;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    @RabbitListener(queues = RabbitConstants.Q_AUTH_PAYMENT_CAPTURED)
    public void onPaymentCaptured(PaymentCapturedEvent event) {
        if (alreadyProcessed(event.eventId(), event.eventType())) {
            log.info("Skipping duplicate delivery of {}", event.eventId());
            return;
        }
        log.info("Payment captured for user {} - activating premium until {}",
                event.userId(), event.premiumUntil());
        userService.applyPremium(event.userId(), true, event.premiumUntil());
        markProcessed(event.eventId(), event.eventType());
    }

    @Transactional
    @RabbitListener(queues = RabbitConstants.Q_AUTH_SUBSCRIPTION_EXPIRED)
    public void onSubscriptionEnded(PaymentCapturedEvent event) {
        if (alreadyProcessed(event.eventId(), event.eventType())) {
            return;
        }
        log.info("Subscription ended for user {} - revoking premium", event.userId());
        userService.applyPremium(event.userId(), false, null);
        markProcessed(event.eventId(), event.eventType());
    }

    private boolean alreadyProcessed(String eventId, String eventType) {
        return eventId != null && processedEventRepository.existsByEventId(eventId);
    }

    private void markProcessed(String eventId, String eventType) {
        if (eventId == null) {
            return;
        }
        processedEventRepository.save(ProcessedEvent.builder()
                .eventId(eventId)
                .eventType(eventType)
                .processedAt(Instant.now())
                .build());
    }
}

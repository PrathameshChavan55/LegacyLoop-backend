package com.legacyloop.payment.publisher;

import com.legacyloop.common.constant.RabbitConstants;
import com.legacyloop.common.enums.NotificationType;
import com.legacyloop.common.event.DomainEvent;
import com.legacyloop.common.event.NotificationDispatchEvent;
import com.legacyloop.common.event.PaymentCapturedEvent;
import com.legacyloop.payment.entity.Payment;
import com.legacyloop.payment.entity.Subscription;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishPaymentCaptured(Payment payment, Subscription subscription) {
        PaymentCapturedEvent event = PaymentCapturedEvent.of(
                payment.getId(), payment.getUserId(), payment.getPlan().getId(),
                payment.getPlan().getName(), payment.getAmount(), payment.getCurrency(),
                payment.getGatewayPaymentId(), subscription.getEndsAt());

        publish(RabbitConstants.PAYMENT_EXCHANGE, RabbitConstants.RK_PAYMENT_CAPTURED, event);

        notify(payment.getUserId(), NotificationType.PREMIUM_ACTIVATED,
                "Premium activated",
                "%s is active until %s. The AI resume builder is unlocked."
                        .formatted(payment.getPlan().getName(), subscription.getEndsAt()),
                "/student/premium");
    }

    public void publishPaymentFailed(Payment payment, String reason) {
        PaymentCapturedEvent event = PaymentCapturedEvent.of(
                payment.getId(), payment.getUserId(), payment.getPlan().getId(),
                payment.getPlan().getName(), payment.getAmount(), payment.getCurrency(),
                payment.getGatewayPaymentId(), null);

        publish(RabbitConstants.PAYMENT_EXCHANGE, RabbitConstants.RK_PAYMENT_FAILED, event);
    }

    public void publishSubscriptionExpired(Subscription subscription) {
        PaymentCapturedEvent event = PaymentCapturedEvent.of(
                subscription.getPayment() == null ? null : subscription.getPayment().getId(),
                subscription.getUserId(), subscription.getPlan().getId(),
                subscription.getPlan().getName(), null, null, null, subscription.getEndsAt());

        publish(RabbitConstants.PAYMENT_EXCHANGE, RabbitConstants.RK_SUBSCRIPTION_EXPIRED, event);
    }

    private void notify(Long userId, NotificationType type, String title, String body, String url) {
        publish(RabbitConstants.NOTIFICATION_EXCHANGE, RabbitConstants.RK_NOTIFICATION_DISPATCH,
                NotificationDispatchEvent.of(userId, type.name(), title, body, url, Map.of(), true));
    }

    private void publish(String exchange, String routingKey, DomainEvent event) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event, message -> {
                message.getMessageProperties().setHeader(RabbitConstants.HEADER_EVENT_ID, event.eventId());
                message.getMessageProperties().setHeader(RabbitConstants.HEADER_EVENT_TYPE, event.eventType());
                return message;
            });
        } catch (Exception ex) {
            // The money already moved. Log loudly - the reconciliation job replays these.
            log.error("CRITICAL: failed to publish {} for a captured payment", event.eventType(), ex);
        }
    }
}

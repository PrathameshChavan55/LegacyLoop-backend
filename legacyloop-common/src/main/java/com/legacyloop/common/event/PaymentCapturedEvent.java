package com.legacyloop.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published by payment-service after the Razorpay webhook signature has been verified.
 * Auth-service consumes this and flips is_premium - payment-service never writes to the auth DB.
 */
public record PaymentCapturedEvent(
        String eventId,
        Instant occurredAt,
        String correlationId,
        Long paymentId,
        Long userId,
        Long planId,
        String planName,
        BigDecimal amount,
        String currency,
        String gatewayPaymentId,
        Instant premiumUntil) implements DomainEvent {

    public static PaymentCapturedEvent of(Long paymentId, Long userId, Long planId, String planName,
                                          BigDecimal amount, String currency, String gatewayPaymentId,
                                          Instant premiumUntil) {
        return new PaymentCapturedEvent(EventFactory.newEventId(), EventFactory.now(),
                EventFactory.correlationId(), paymentId, userId, planId, planName, amount,
                currency, gatewayPaymentId, premiumUntil);
    }
}

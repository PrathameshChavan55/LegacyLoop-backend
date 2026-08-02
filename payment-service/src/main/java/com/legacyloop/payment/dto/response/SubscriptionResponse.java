package com.legacyloop.payment.dto.response;

import java.time.Instant;

public record SubscriptionResponse(
        Long id,
        String planName,
        String status,
        Instant startsAt,
        Instant endsAt,
        boolean active,
        long daysRemaining) {
}

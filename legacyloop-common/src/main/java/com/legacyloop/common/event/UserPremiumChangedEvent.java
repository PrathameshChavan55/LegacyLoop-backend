package com.legacyloop.common.event;

import java.time.Instant;

public record UserPremiumChangedEvent(
        String eventId,
        Instant occurredAt,
        String correlationId,
        Long userId,
        boolean premium,
        Instant premiumUntil) implements DomainEvent {

    public static UserPremiumChangedEvent of(Long userId, boolean premium, Instant premiumUntil) {
        return new UserPremiumChangedEvent(EventFactory.newEventId(), EventFactory.now(),
                EventFactory.correlationId(), userId, premium, premiumUntil);
    }
}

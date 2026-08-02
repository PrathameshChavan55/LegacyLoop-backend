package com.legacyloop.common.event;

import java.time.Instant;

/**
 * Every message on the broker carries these three fields.
 * {@code eventId} is what makes consumers idempotent: a consumer records the id it has
 * processed and treats a redelivery of the same id as a no-op.
 */
public interface DomainEvent {

    String eventId();

    Instant occurredAt();

    String correlationId();

    default String eventType() {
        return getClass().getSimpleName();
    }
}

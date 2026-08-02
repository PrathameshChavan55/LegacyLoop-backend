package com.legacyloop.common.event;

import java.time.Instant;
import java.util.Map;

/**
 * The one and only way any service asks for a user-facing notification.
 * Feed-service consumes it, persists it in MongoDB and pushes it over STOMP.
 */
public record NotificationDispatchEvent(
        String eventId,
        Instant occurredAt,
        String correlationId,
        Long recipientUserId,
        String type,
        String title,
        String body,
        String actionUrl,
        Map<String, String> metadata,
        boolean alsoEmail) implements DomainEvent {

    public static NotificationDispatchEvent of(Long recipientUserId, String type, String title,
                                               String body, String actionUrl,
                                               Map<String, String> metadata, boolean alsoEmail) {
        return new NotificationDispatchEvent(EventFactory.newEventId(), EventFactory.now(),
                EventFactory.correlationId(), recipientUserId, type, title, body, actionUrl,
                metadata == null ? Map.of() : metadata, alsoEmail);
    }
}

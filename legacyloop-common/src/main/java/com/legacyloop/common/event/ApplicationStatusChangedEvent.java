package com.legacyloop.common.event;

import java.time.Instant;

public record ApplicationStatusChangedEvent(
        String eventId,
        Instant occurredAt,
        String correlationId,
        Long applicationId,
        Long jobId,
        Long studentUserId,
        String jobTitle,
        String previousStatus,
        String newStatus,
        Long changedByUserId) implements DomainEvent {

    public static ApplicationStatusChangedEvent of(Long applicationId, Long jobId, Long studentUserId,
                                                   String jobTitle, String previousStatus,
                                                   String newStatus, Long changedByUserId) {
        return new ApplicationStatusChangedEvent(EventFactory.newEventId(), EventFactory.now(),
                EventFactory.correlationId(), applicationId, jobId, studentUserId, jobTitle,
                previousStatus, newStatus, changedByUserId);
    }
}

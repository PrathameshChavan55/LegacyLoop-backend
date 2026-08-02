package com.legacyloop.common.event;

import java.time.Instant;

public record UserRegisteredEvent(
        String eventId,
        Instant occurredAt,
        String correlationId,
        Long userId,
        String email,
        String fullName,
        String role,
        String prn,
        String batchId,
        Integer graduationYear,
        String companyName) implements DomainEvent {

    public static UserRegisteredEvent of(Long userId, String email, String fullName, String role,
                                         String prn, String batchId, Integer graduationYear, String companyName) {
        return new UserRegisteredEvent(EventFactory.newEventId(), EventFactory.now(),
                EventFactory.correlationId(), userId, email, fullName, role,
                prn, batchId, graduationYear, companyName);
    }
}

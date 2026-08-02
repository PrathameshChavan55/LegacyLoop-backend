package com.legacyloop.common.event;

import java.time.Instant;

/** Published by core-service the moment a student applies (SRS REQ-3.3). */
public record ApplicationSubmittedEvent(
        String eventId,
        Instant occurredAt,
        String correlationId,
        Long applicationId,
        Long jobId,
        Long studentUserId,
        Long postedByUserId,
        String resumeS3Key,
        String jobTitle,
        String jobDescription,
        String requiredSkills) implements DomainEvent {

    public static ApplicationSubmittedEvent of(Long applicationId, Long jobId, Long studentUserId,
                                               Long postedByUserId, String resumeS3Key, String jobTitle,
                                               String jobDescription, String requiredSkills) {
        return new ApplicationSubmittedEvent(EventFactory.newEventId(), EventFactory.now(),
                EventFactory.correlationId(), applicationId, jobId, studentUserId, postedByUserId,
                resumeS3Key, jobTitle, jobDescription, requiredSkills);
    }
}

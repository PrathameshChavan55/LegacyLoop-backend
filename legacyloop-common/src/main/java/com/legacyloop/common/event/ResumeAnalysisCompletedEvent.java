package com.legacyloop.common.event;

import java.time.Instant;
import java.util.List;

/** Emitted by the AI consumer inside core-service once Gemini/Ollama returns (SRS REQ-6.2). */
public record ResumeAnalysisCompletedEvent(
        String eventId,
        Instant occurredAt,
        String correlationId,
        Long analysisId,
        Long applicationId,
        Long studentUserId,
        Integer atsScore,
        List<String> matchedSkills,
        List<String> missingSkills,
        String suggestions,
        boolean failed,
        String failureReason) implements DomainEvent {

    public static ResumeAnalysisCompletedEvent success(Long analysisId, Long applicationId, Long studentUserId,
                                                       Integer atsScore, List<String> matchedSkills,
                                                       List<String> missingSkills, String suggestions) {
        return new ResumeAnalysisCompletedEvent(EventFactory.newEventId(), EventFactory.now(),
                EventFactory.correlationId(), analysisId, applicationId, studentUserId, atsScore,
                matchedSkills, missingSkills, suggestions, false, null);
    }

    public static ResumeAnalysisCompletedEvent failure(Long applicationId, Long studentUserId, String reason) {
        return new ResumeAnalysisCompletedEvent(EventFactory.newEventId(), EventFactory.now(),
                EventFactory.correlationId(), null, applicationId, studentUserId, null,
                List.of(), List.of(), null, true, reason);
    }
}

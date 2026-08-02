package com.legacyloop.core.service.ai;

import org.springframework.stereotype.Component;

/**
 * Prompts live in one class so they can be tuned without touching business logic.
 * The resume text is truncated: a 15-page CV would otherwise blow the context window and
 * the cost, and the first ~12k characters carry the signal.
 */
@Component
public class AtsPromptBuilder {

    private static final int MAX_RESUME_CHARS = 12000;
    private static final int MAX_JD_CHARS = 6000;

    public String systemPrompt() {
        return """
                You are an applicant tracking system (ATS) evaluator for a campus placement portal.
                Compare a candidate resume against a job description and score the match.

                Respond with RAW JSON ONLY. No markdown, no code fences, no commentary.
                Schema:
                {
                  "atsScore": <integer 0-100>,
                  "matchedSkills": [<skills present in BOTH the resume and the job>],
                  "missingSkills": [<skills the job requires that the resume lacks>],
                  "suggestions": "<2-4 sentences of specific, actionable advice>"
                }

                Scoring guidance:
                - 80-100: strong match, most required skills evidenced with real projects
                - 60-79: solid match with a few notable gaps
                - 40-59: partial match, significant gaps
                - 0-39: weak match
                Be honest. Inflated scores make the tool useless to the student.
                """;
    }

    public String userPrompt(String resumeText, String jobTitle, String jobDescription,
                             String requiredSkills) {
        return """
                JOB TITLE:
                %s

                REQUIRED SKILLS:
                %s

                JOB DESCRIPTION:
                %s

                CANDIDATE RESUME:
                %s
                """.formatted(
                safe(jobTitle, 200),
                safe(requiredSkills, 500),
                safe(jobDescription, MAX_JD_CHARS),
                safe(resumeText, MAX_RESUME_CHARS));
    }

    private String safe(String value, int max) {
        if (value == null || value.isBlank()) {
            return "(not provided)";
        }
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max) + "\n...(truncated)";
    }
}

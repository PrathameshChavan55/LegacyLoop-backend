package com.legacyloop.core.service.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** The JSON shape the model is instructed to return (SRS REQ-6.2). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AtsAnalysisResult(
        Integer atsScore,
        List<String> matchedSkills,
        List<String> missingSkills,
        String suggestions) {

    public AtsAnalysisResult {
        atsScore = atsScore == null ? 0 : Math.clamp(atsScore, 0, 100);
        matchedSkills = matchedSkills == null ? List.of() : matchedSkills;
        missingSkills = missingSkills == null ? List.of() : missingSkills;
    }
}

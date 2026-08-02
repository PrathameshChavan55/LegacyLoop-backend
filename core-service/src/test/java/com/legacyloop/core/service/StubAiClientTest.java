package com.legacyloop.core.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legacyloop.core.service.ai.AtsAnalysisResult;
import com.legacyloop.core.service.ai.AtsPromptBuilder;
import com.legacyloop.core.service.ai.StubAiClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The offline evaluator is what keeps the demo alive when Gemini is unreachable, so it gets
 * real tests rather than being treated as throwaway code.
 */
class StubAiClientTest {

    private final StubAiClient client = new StubAiClient();
    private final AtsPromptBuilder promptBuilder = new AtsPromptBuilder();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private AtsAnalysisResult score(String resume, String requiredSkills) throws Exception {
        String prompt = promptBuilder.userPrompt(resume, "Java Developer",
                "We need a backend engineer.", requiredSkills);
        return objectMapper.readValue(client.complete(promptBuilder.systemPrompt(), prompt),
                AtsAnalysisResult.class);
    }

    @Test
    @DisplayName("a resume covering every required skill scores 100")
    void perfectMatch() throws Exception {
        AtsAnalysisResult result = score(
                "Experienced with Java, Spring Boot and MySQL on production systems.",
                "Java,Spring Boot,MySQL");

        assertThat(result.atsScore()).isEqualTo(100);
        assertThat(result.missingSkills()).isEmpty();
        assertThat(result.matchedSkills()).contains("Java", "Spring Boot", "MySQL");
    }

    @Test
    @DisplayName("missing skills are reported, not silently dropped")
    void partialMatch() throws Exception {
        AtsAnalysisResult result = score(
                "Built REST APIs with Java and Spring Boot.",
                "Java,Spring Boot,Kubernetes,Kafka");

        assertThat(result.atsScore()).isEqualTo(50);
        assertThat(result.missingSkills()).containsExactlyInAnyOrder("Kubernetes", "Kafka");
    }

    @Test
    @DisplayName("a resume with none of the required skills scores zero")
    void noMatch() throws Exception {
        AtsAnalysisResult result = score("Graphic designer, Photoshop and Illustrator.",
                "Java,Spring Boot");

        assertThat(result.atsScore()).isZero();
        assertThat(result.matchedSkills()).isEmpty();
    }

    @Test
    @DisplayName("the score is always clamped into 0-100")
    void scoreIsAlwaysInRange() {
        assertThat(new AtsAnalysisResult(250, null, null, null).atsScore()).isEqualTo(100);
        assertThat(new AtsAnalysisResult(-40, null, null, null).atsScore()).isZero();
        assertThat(new AtsAnalysisResult(null, null, null, null).atsScore()).isZero();
    }

    @Test
    @DisplayName("null skill lists become empty lists, never NPEs downstream")
    void nullListsAreNormalised() {
        AtsAnalysisResult result = new AtsAnalysisResult(50, null, null, null);
        assertThat(result.matchedSkills()).isEmpty();
        assertThat(result.missingSkills()).isEmpty();
    }
}

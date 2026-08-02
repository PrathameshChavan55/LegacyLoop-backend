package com.legacyloop.core.service.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Chooses the provider from configuration, and falls back to the offline evaluator when the
 * chosen one fails - the student still gets a score instead of an error.
 */
@Slf4j
@Component
public class AiClientResolver {

    private final GeminiAiClient gemini;
    private final OllamaAiClient ollama;
    private final StubAiClient stub;
    private final String configured;

    public AiClientResolver(GeminiAiClient gemini, OllamaAiClient ollama, StubAiClient stub,
                            @Value("${legacyloop.ai.provider:STUB}") String configured) {
        this.gemini = gemini;
        this.ollama = ollama;
        this.stub = stub;
        this.configured = configured == null ? "STUB" : configured.trim().toUpperCase();
    }

    public AiClient primary() {
        return switch (configured) {
            case "GEMINI" -> gemini;
            case "OLLAMA" -> ollama;
            default -> stub;
        };
    }

    public AiClient fallback() {
        return stub;
    }
}

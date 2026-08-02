package com.legacyloop.core.service.ai;

import com.legacyloop.common.exception.BusinessException;
import com.legacyloop.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Google AI Studio (Gemini) via the generateContent REST endpoint. */
@Slf4j
@Component
public class GeminiAiClient implements AiClient {

    private final RestTemplate restTemplate;
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public GeminiAiClient(RestTemplateBuilder builder,
                          @Value("${legacyloop.ai.gemini.api-key:}") String apiKey,
                          @Value("${legacyloop.ai.gemini.model:gemini-2.0-flash}") String model,
                          @Value("${legacyloop.ai.gemini.base-url:https://generativelanguage.googleapis.com}")
                          String baseUrl) {
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(45))   // LLMs are slow; 5s would time out constantly
                .build();
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String complete(String systemPrompt, String userPrompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException(ErrorCode.AI_PROVIDER_ERROR,
                    "GEMINI_API_KEY is not configured");
        }

        String url = "%s/v1beta/models/%s:generateContent?key=%s".formatted(baseUrl, model, apiKey);

        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user",
                        "parts", List.of(Map.of("text", userPrompt)))),
                "generationConfig", Map.of(
                        "temperature", 0.2,          // deterministic-ish: this is scoring, not creative writing
                        "maxOutputTokens", 1024,
                        "responseMimeType", "application/json"));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            Map<String, Object> response = restTemplate
                    .postForObject(url, new HttpEntity<>(body, headers), Map.class);
            return extractText(response);
        } catch (RestClientException ex) {
            log.error("Gemini call failed", ex);
            throw new BusinessException(ErrorCode.AI_PROVIDER_ERROR, "Gemini did not respond", null, ex);
        }
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> response) {
        if (response == null) {
            throw new BusinessException(ErrorCode.AI_PROVIDER_ERROR, "Empty response from Gemini");
        }
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
        if (candidates == null || candidates.isEmpty()) {
            throw new BusinessException(ErrorCode.AI_PROVIDER_ERROR,
                    "Gemini returned no candidates (the prompt may have been filtered)");
        }
        Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
        return String.valueOf(parts.get(0).get("text"));
    }

    @Override
    public String providerName() {
        return "GEMINI";
    }
}

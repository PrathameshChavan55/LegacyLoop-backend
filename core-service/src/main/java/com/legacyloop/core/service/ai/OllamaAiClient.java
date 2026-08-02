package com.legacyloop.core.service.ai;

import com.legacyloop.common.exception.BusinessException;
import com.legacyloop.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Map;

/** Local fallback - no API key, no quota, no internet. */
@Slf4j
@Component
public class OllamaAiClient implements AiClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String model;

    public OllamaAiClient(RestTemplateBuilder builder,
                          @Value("${legacyloop.ai.ollama.base-url:http://localhost:11434}") String baseUrl,
                          @Value("${legacyloop.ai.ollama.model:llama3}") String model) {
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(120))  // a local 8B model on CPU is slow
                .build();
        this.baseUrl = baseUrl;
        this.model = model;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String complete(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "system", systemPrompt,
                "prompt", userPrompt,
                "format", "json",
                "stream", false,
                "options", Map.of("temperature", 0.2));
        try {
            Map<String, Object> response = restTemplate
                    .postForObject(baseUrl + "/api/generate", new HttpEntity<>(body), Map.class);
            if (response == null || response.get("response") == null) {
                throw new BusinessException(ErrorCode.AI_PROVIDER_ERROR, "Empty response from Ollama");
            }
            return String.valueOf(response.get("response"));
        } catch (RestClientException ex) {
            log.error("Ollama call failed", ex);
            throw new BusinessException(ErrorCode.AI_PROVIDER_ERROR, "Ollama did not respond", null, ex);
        }
    }

    @Override
    public String providerName() {
        return "OLLAMA";
    }
}

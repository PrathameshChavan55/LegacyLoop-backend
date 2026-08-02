package com.legacyloop.core.service.ai;

/**
 * One interface, three implementations (Gemini, Ollama, Stub). Swapping providers is a
 * config change, never a code change - which is also what makes the demo safe when the
 * Gemini quota runs out.
 */
public interface AiClient {

    /** @return raw model output, expected to be JSON */
    String complete(String systemPrompt, String userPrompt);

    String providerName();
}

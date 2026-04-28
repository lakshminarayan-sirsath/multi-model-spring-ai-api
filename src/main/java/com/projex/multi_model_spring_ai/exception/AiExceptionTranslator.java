package com.projex.multi_model_spring_ai.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

import java.util.function.Supplier;

@Slf4j
@Component
public class AiExceptionTranslator {

    /**
     * Wraps any AI call and translates raw exceptions to clean domain exceptions.
     * Usage: translator.execute("gemini", () -> geminiClient.prompt()...call().content())
     */
    public String execute(String modelName, Supplier<String> aiCall) {
        try {
            return aiCall.get();

        } catch (NonTransientAiException ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : "";
            log.error("AI call failed for model [{}]: {}", modelName, msg);

            // 404 → model not found in Ollama
            if (msg.contains("404") || msg.contains("not found")) {
                throw new ModelNotFoundException(modelName);
            }

            // 429 → quota exceeded (Gemini rate limit / billing)
            if (msg.contains("429") || msg.contains("quota") || msg.contains("RESOURCE_EXHAUSTED")) {
                throw new AiQuotaExceededException(modelName);
            }

            // 401/403 → auth failure (invalid/expired API key)
            if (msg.contains("401") || msg.contains("403")
                    || msg.contains("API_KEY") || msg.contains("PERMISSION_DENIED")) {
                throw new AiAuthException(modelName);
            }

            // fallback for other non-transient errors
            throw new AiException(modelName, "AI request failed: " + msg, ex);

        } catch (ResourceAccessException ex) {
            // Ollama service is down / unreachable
            log.error("AI service unreachable for model [{}]: {}", modelName, ex.getMessage());
            throw new AiServiceUnavailableException(modelName, ex);

        } catch (Exception ex) {
            log.error("Unexpected error for model [{}]: {}", modelName, ex.getMessage());
            throw new AiException(modelName, "Unexpected AI error: " + ex.getMessage(), ex);
        }
    }
}
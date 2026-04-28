package com.projex.multi_model_spring_ai.exception;

// Ollama service is completely down
public class AiServiceUnavailableException extends AiException {
    public AiServiceUnavailableException(String model, Throwable cause) {
        super(model, "AI service is unreachable for model: " + model, cause);
    }
}
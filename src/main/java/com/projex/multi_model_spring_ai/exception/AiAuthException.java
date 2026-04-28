package com.projex.multi_model_spring_ai.exception;

// Gemini API key invalid or expired
public class AiAuthException extends AiException {
    public AiAuthException(String model) {
        super(model, "API key is invalid or expired for: " + model);
    }
}
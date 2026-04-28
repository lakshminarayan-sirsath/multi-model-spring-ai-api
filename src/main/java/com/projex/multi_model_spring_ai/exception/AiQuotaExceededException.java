package com.projex.multi_model_spring_ai.exception;

// Gemini quota exceeded or billing ended
public class AiQuotaExceededException extends AiException {
    public AiQuotaExceededException(String model) {
        super(model, "API quota exceeded or billing limit reached for: " + model);
    }
}
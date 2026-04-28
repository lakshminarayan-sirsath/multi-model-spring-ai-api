package com.projex.multi_model_spring_ai.exception;

// Ollama model not pulled / not found
public class ModelNotFoundException extends AiException {
    public ModelNotFoundException(String model) {
        super(model, "Model '" + model + "' is not available in Ollama. Run: ollama pull " + model);
    }
}
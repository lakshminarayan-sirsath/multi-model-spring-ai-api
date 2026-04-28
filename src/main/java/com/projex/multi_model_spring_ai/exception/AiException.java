package com.projex.multi_model_spring_ai.exception;

// Base class for all AI exceptions
public class AiException extends RuntimeException {
    private final String model;

    public AiException(String model, String message) {
        super(message);
        this.model = model;
    }

    public AiException(String model, String message, Throwable cause) {
        super(message, cause);
        this.model = model;
    }

    public String getModel() { return model; }
}
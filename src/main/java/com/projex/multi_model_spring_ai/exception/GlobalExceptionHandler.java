package com.projex.multi_model_spring_ai.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 404 — Ollama model not pulled
    @ExceptionHandler(ModelNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleModelNotFound(ModelNotFoundException ex) {
        log.warn("Model not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.builder()
                        .status(404)
                        .error("Model Not Found")
                        .message(ex.getMessage())
                        .model(ex.getModel())
                        .hint("Run in terminal: ollama pull " + ex.getModel())
                        .timestamp(LocalDateTime.now())
                        .build());
    }

    // 503 — Ollama service is down
    @ExceptionHandler(AiServiceUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleServiceUnavailable(AiServiceUnavailableException ex) {
        log.error("AI service down: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiErrorResponse.builder()
                        .status(503)
                        .error("AI Service Unavailable")
                        .message(ex.getMessage())
                        .model(ex.getModel())
                        .hint("Ensure Ollama is running: ollama serve")
                        .timestamp(LocalDateTime.now())
                        .build());
    }

    // 429 — Gemini quota / billing exhausted
    @ExceptionHandler(AiQuotaExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleQuotaExceeded(AiQuotaExceededException ex) {
        log.error("Quota exceeded: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(ApiErrorResponse.builder()
                        .status(429)
                        .error("API Quota Exceeded")
                        .message(ex.getMessage())
                        .model(ex.getModel())
                        .hint("Check your Gemini billing at console.cloud.google.com or wait for quota reset")
                        .timestamp(LocalDateTime.now())
                        .build());
    }

    // 401 — Gemini API key invalid/expired
    @ExceptionHandler(AiAuthException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthFailure(AiAuthException ex) {
        log.error("Auth failure: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.builder()
                        .status(401)
                        .error("Authentication Failed")
                        .message(ex.getMessage())
                        .model(ex.getModel())
                        .hint("Verify GOOGLE_API_KEY env variable is set and not expired")
                        .timestamp(LocalDateTime.now())
                        .build());
    }

    // 400 — Invalid model name passed by user
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.builder()
                        .status(400)
                        .error("Bad Request")
                        .message(ex.getMessage())
                        .model("unknown")
                        .hint("Valid model values: fast | code | gemini")
                        .timestamp(LocalDateTime.now())
                        .build());
    }

    // 500 — All other unexpected failures
    @ExceptionHandler(AiException.class)
    public ResponseEntity<ApiErrorResponse> handleGenericAiError(AiException ex) {
        log.error("Unexpected AI error for model [{}]: {}", ex.getModel(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiErrorResponse.builder()
                        .status(500)
                        .error("AI Error")
                        .message(ex.getMessage())
                        .model(ex.getModel())
                        .hint("Check application logs for full stack trace")
                        .timestamp(LocalDateTime.now())
                        .build());
    }
}
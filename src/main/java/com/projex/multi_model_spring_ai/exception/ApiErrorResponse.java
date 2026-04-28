package com.projex.multi_model_spring_ai.exception;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class ApiErrorResponse {
    private int status;
    private String error;
    private String message;
    private String model;
    private String hint;           // actionable fix for developer
    private LocalDateTime timestamp;
}
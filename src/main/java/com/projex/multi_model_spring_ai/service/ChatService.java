package com.projex.multi_model_spring_ai.service;

public interface ChatService {

    // Manual model selection
    String chat(String model, String message);

    // Smart routing based on message
    String smartChat(String message);
}
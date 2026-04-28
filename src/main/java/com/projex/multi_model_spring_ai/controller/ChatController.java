package com.projex.multi_model_spring_ai.controller;

import com.projex.multi_model_spring_ai.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(name = "Chat API", description = "Multi-model AI chat — Ollama + Gemini")
public class ChatController {

    private final ChatService chatService;

    // 👉 Chat using selected model (fast | code | gemini)
    @GetMapping("/{model}")
    @Operation(
            summary = "Chat with a specific model",
            description = "Valid model values: fast | code | gemini"
    )
    public String chat(
            @Parameter(description = "Model to use: fast | code | gemini")
            @PathVariable String model,
            @Parameter(description = "Your message")
            @RequestParam String message) {
        return chatService.chat(model, message);
    }

    // 👉 Smart chat (auto-select best model based on message)
    @GetMapping("/smart")
    @Operation(
            summary = "Smart chat — auto-routes to best model",
            description = "Detects code intent → codellama, short message → llama3:8b, else → gemini"
    )
    public String smartChat(
            @Parameter(description = "Your message")
            @RequestParam String message) {
        return chatService.smartChat(message);
    }

    // 👉 Simple ping test endpoint (returns Pong)
    @GetMapping("/ping")
    @Operation(
            summary = "Default Test Response",
            description = "Returns a default test response ping->pong"
    )
    public ResponseEntity<String> ping(
            @Parameter(description = "Test parameter ping")
            @RequestParam String ping
    ) {
        return ResponseEntity.ok("Pong");
    }
}

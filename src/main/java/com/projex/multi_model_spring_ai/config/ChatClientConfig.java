package com.projex.multi_model_spring_ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {

    // ⚡ Fast client — llama3:8b
    @Bean
    @Qualifier("fastClient")
    public ChatClient fastClient(
            @Qualifier("fastModel") ChatModel model) {
        return ChatClient.builder(model)
                .defaultSystem("You are a fast, concise assistant. Keep answers short.")
                .build();
    }

    // 💻 Code client — codellama
    @Bean
    @Qualifier("codeClient")
    public ChatClient codeClient(
            @Qualifier("codeModel") ChatModel model) {
        return ChatClient.builder(model)
                .defaultSystem("You are an expert programmer. Return clean, well-commented code only.")
                .build();
    }

    // ☁️ Gemini client — inject by concrete type (no qualifier guessing)
    @Bean
    @Qualifier("geminiClient")
    public ChatClient geminiClient(GoogleGenAiChatModel model) {   // ✅ correct class
        return ChatClient.builder(model)
                .defaultSystem("You are a powerful cloud AI assistant.")
                .build();
    }
}
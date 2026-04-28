package com.projex.multi_model_spring_ai.config;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;  // ✅ correct class
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class AIModelConfig {

    private final OllamaProperties props;
    private final OllamaApi ollamaApi;  // auto-configured from spring.ai.ollama.base-url

    // ⚡ Fast model — llama3:8b
    @Bean
    @Qualifier("fastModel")
    public ChatModel fastModel() {
        return OllamaChatModel.builder()
                .ollamaApi(ollamaApi)
                .defaultOptions(
                        OllamaChatOptions.builder()
                                .model(props.getFast().getName())
                                .temperature(props.getFast().getTemperature())
                                .numPredict(props.getFast().getMaxTokens())
                                .build()
                )
                .build();
    }

    // 💻 Code model — codellama
    @Bean
    @Qualifier("codeModel")
    public ChatModel codeModel() {
        return OllamaChatModel.builder()
                .ollamaApi(ollamaApi)
                .defaultOptions(
                        OllamaChatOptions.builder()
                                .model(props.getCode().getName())
                                .temperature(props.getCode().getTemperature())
                                .numPredict(props.getCode().getMaxTokens())
                                .build()
                )
                .build();
    }

    // ☁️ Gemini — NO bean here.
    // GoogleGenerativeAiChatModel is auto-configured by spring-ai-starter-model-google-genai
    // Injected by concrete type in ChatClientConfig — no qualifier guessing needed.
}
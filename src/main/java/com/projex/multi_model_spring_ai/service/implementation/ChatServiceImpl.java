package com.projex.multi_model_spring_ai.service.implementation;

import com.projex.multi_model_spring_ai.exception.AiExceptionTranslator;
import com.projex.multi_model_spring_ai.service.ChatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ChatServiceImpl implements ChatService {

    private final ChatClient fastClient;
    private final ChatClient codeClient;
    private final ChatClient geminiClient;
    private final AiExceptionTranslator translator;  // ✅ injected

    public ChatServiceImpl(
            @Qualifier("fastClient")   ChatClient fastClient,
            @Qualifier("codeClient")   ChatClient codeClient,
            @Qualifier("geminiClient") ChatClient geminiClient,
            AiExceptionTranslator translator
    ) {
        this.fastClient   = fastClient;
        this.codeClient   = codeClient;
        this.geminiClient = geminiClient;
        this.translator   = translator;
    }

    @Override
    public String chat(String model, String message) {
        log.info("Manual route → model: [{}]", model);

        return switch (model.toLowerCase().trim()) {
            case "fast"   -> translator.execute("llama3:8b",
                    () -> fastClient.prompt().user(message).call().content());

            case "code"   -> translator.execute("codellama",
                    () -> codeClient.prompt().user(message).call().content());

            case "gemini" -> translator.execute("gemini-1.5-flash",
                    () -> geminiClient.prompt().user(message).call().content());

            default -> throw new IllegalArgumentException(
                    "Unknown model: [" + model + "]. Valid: fast | code | gemini");
        };
    }

    @Override
    public String smartChat(String message) {
        String lower = message.toLowerCase();

        if (lower.contains("code") || lower.contains("function")
                || lower.contains("class") || lower.contains("bug")) {
            log.info("Smart route → codeModel");
            return translator.execute("codellama",
                    () -> codeClient.prompt().user(message).call().content());
        }

        if (message.length() < 80) {
            log.info("Smart route → fastModel");
            return translator.execute("llama3:8b",
                    () -> fastClient.prompt().user(message).call().content());
        }

        log.info("Smart route → geminiModel");
        return translator.execute("gemini-1.5-flash",
                () -> geminiClient.prompt().user(message).call().content());
    }


}
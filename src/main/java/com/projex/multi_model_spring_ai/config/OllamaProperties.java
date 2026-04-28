package com.projex.multi_model_spring_ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "ai.models")
public class OllamaProperties {

    private ModelConfig fast = new ModelConfig();
    private ModelConfig code = new ModelConfig();

    @Data
    public static class ModelConfig {
        private String name;
        private double temperature = 0.7;
        private int maxTokens = 200;
    }
}
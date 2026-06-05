package com.bhagwat.retail.community.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    @Value("${spring.ai.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;

    @Value("${spring.ai.ollama.chat.options.model:gemma2:2b}")
    private String model;

    @Value("${spring.ai.ollama.chat.options.temperature:0.3}")
    private Double temperature;

    @Bean
    public OllamaApi ollamaApi() {
        return OllamaApi.builder().baseUrl(ollamaBaseUrl).build();
    }

    @Bean
    public ChatModel chatModel(OllamaApi ollamaApi) {
        OllamaOptions options = OllamaOptions.builder()
                .model(model)
                .temperature(temperature)
                .build();
        return OllamaChatModel.builder()
                .ollamaApi(ollamaApi)
                .defaultOptions(options)
                .build();
    }
}

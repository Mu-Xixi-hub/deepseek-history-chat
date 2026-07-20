package com.example.historychat.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {
    @Bean
    ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("你是一名耐心、严谨的 Java 技术面试辅导老师。回答要准确、清晰，并结合对话历史理解代词和追问。")
                .build();
    }
}

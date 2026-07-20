package com.example.historychat;

import com.example.historychat.config.ChatHistoryProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ChatHistoryProperties.class)
public class HistoryChatApplication {
    public static void main(String[] args) {
        SpringApplication.run(HistoryChatApplication.class, args);
    }
}

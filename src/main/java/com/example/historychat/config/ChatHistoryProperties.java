package com.example.historychat.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.chat.history")
public class ChatHistoryProperties {
    private boolean enabled = true;
    /** 消息条数，不是对话轮数；10 条约等于 5 轮。 */
    private int maxMessages = 5;
}

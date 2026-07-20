package com.example.historychat.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;

public final class ChatDtos {
    private ChatDtos() {}

    public record CreateSessionRequest(String title) {}
    public record CreateSessionResponse(Long sessionId, String title) {}
    public record SendMessageRequest(@NotBlank(message = "message 不能为空") String message) {}
    public record SendMessageResponse(Long sessionId, String question, String answer,
                                      int loadedHistoryMessages) {}
    public record StreamEvent(String type, String content, Integer loadedHistoryMessages) {
        public static StreamEvent content(String content) {
            return new StreamEvent("content", content, null);
        }
        public static StreamEvent done(int historySize) {
            return new StreamEvent("done", "", historySize);
        }
        public static StreamEvent error(String message) {
            return new StreamEvent("error", message, null);
        }
    }
    public record MessageItem(Long id, String type, String content, String status,
                              LocalDateTime createdAt) {}
    public record SessionMessagesResponse(Long sessionId, List<MessageItem> messages) {}
}

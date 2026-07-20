package com.example.historychat.service;

import com.example.historychat.entity.ChatMessageEntity;
import com.example.historychat.entity.ChatSessionEntity;
import com.example.historychat.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ChatMessagePersistenceService {
    private final ChatMessageRepository messageRepository;

    @Transactional
    public ChatMessageEntity save(ChatSessionEntity session, ChatMessageEntity.MessageType type,
                                  String content, ChatMessageEntity.MessageStatus status) {
        ChatMessageEntity message = new ChatMessageEntity();
        message.setSession(session);
        message.setType(type);
        message.setContent(content);
        message.setStatus(status);
        return messageRepository.save(message);
    }
}

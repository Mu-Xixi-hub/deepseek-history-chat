package com.example.historychat.service;

import com.example.historychat.config.ChatHistoryProperties;
import com.example.historychat.dto.ChatDtos.*;
import com.example.historychat.entity.ChatMessageEntity;
import com.example.historychat.entity.ChatSessionEntity;
import com.example.historychat.exception.BusinessException;
import com.example.historychat.repository.ChatMessageRepository;
import com.example.historychat.repository.ChatSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final ChatMessagePersistenceService persistenceService;
    private final ChatHistoryProperties historyProperties;
    private final ChatClient chatClient;

    public CreateSessionResponse createSession(CreateSessionRequest request) {
        ChatSessionEntity session = new ChatSessionEntity();
        String title = request == null || request.title() == null || request.title().isBlank()
                ? "新对话" : request.title().trim();
        session.setTitle(title);
        sessionRepository.save(session);
        return new CreateSessionResponse(session.getId(), session.getTitle());
    }

    public Flux<StreamEvent> sendMessageStream(Long sessionId, String question) {
        ChatSessionEntity session = findSession(sessionId);

        // 先加载旧历史，数据库此时还没有当前问题，因此不会重复注入。
        List<Message> history = loadHistoryMessages(sessionId);
        persistenceService.save(session, ChatMessageEntity.MessageType.USER, question,
                ChatMessageEntity.MessageStatus.COMPLETED);

        StringBuilder completeAnswer = new StringBuilder();
        Flux<String> modelOutput = Flux.defer(() -> chatClient.prompt()
                .messages(history)
                .user(question)
                .stream()
                .content());

        return modelOutput
                .filter(chunk -> chunk != null && !chunk.isEmpty())
                .map(chunk -> {
                    completeAnswer.append(chunk);
                    return StreamEvent.content(chunk);
                })
                .concatWith(Mono.defer(() -> {
                    if (completeAnswer.isEmpty()) {
                        return Mono.error(new IllegalStateException("模型返回内容为空"));
                    }
                    persistenceService.save(session, ChatMessageEntity.MessageType.ASSISTANT,
                            completeAnswer.toString(), ChatMessageEntity.MessageStatus.COMPLETED);
                    return Mono.just(StreamEvent.done(history.size()));
                }))
                .onErrorResume(e -> {
                    persistenceService.save(session, ChatMessageEntity.MessageType.ASSISTANT,
                            "模型调用失败：" + rootMessage(e), ChatMessageEntity.MessageStatus.FAILED);
                    return Flux.just(StreamEvent.error(
                            "DeepSeek 调用失败，请检查 API Key、网络和模型配置"));
                });
    }

    public SessionMessagesResponse listMessages(Long sessionId) {
        findSession(sessionId);
        List<MessageItem> items = messageRepository.findBySessionIdOrderByIdAsc(sessionId).stream()
                .map(m -> new MessageItem(m.getId(), m.getType().name(), m.getContent(),
                        m.getStatus().name(), m.getCreatedAt()))
                .toList();
        return new SessionMessagesResponse(sessionId, items);
    }

    private List<Message> loadHistoryMessages(Long sessionId) {
        if (!historyProperties.isEnabled() || historyProperties.getMaxMessages() <= 0) {
            return List.of();
        }
        List<ChatMessageEntity> recent = messageRepository.findBySessionIdAndStatusOrderByIdDesc(
                sessionId, ChatMessageEntity.MessageStatus.COMPLETED,
                PageRequest.of(0, historyProperties.getMaxMessages()));
        List<ChatMessageEntity> chronological = new ArrayList<>(recent);
        Collections.reverse(chronological);
        return chronological.stream()
                .map(m -> m.getType() == ChatMessageEntity.MessageType.USER
                        ? (Message) new UserMessage(m.getContent())
                        : (Message) new AssistantMessage(m.getContent()))
                .toList();
    }

    private ChatSessionEntity findSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException("会话不存在：" + sessionId));
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }
}

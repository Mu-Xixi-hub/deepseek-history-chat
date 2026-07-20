package com.example.historychat.controller;

import com.example.historychat.dto.ChatDtos.*;
import com.example.historychat.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat/sessions")
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;

    @PostMapping
    public CreateSessionResponse createSession(@RequestBody(required = false) CreateSessionRequest request) {
        return chatService.createSession(request);
    }

    @PostMapping(value = "/{sessionId}/messages/stream",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<StreamEvent>> sendMessageStream(
            @PathVariable Long sessionId,
            @Valid @RequestBody SendMessageRequest request) {
        return chatService.sendMessageStream(sessionId, request.message().trim())
                .map(event -> ServerSentEvent.<StreamEvent>builder()
                        .event(event.type())
                        .data(event)
                        .build());
    }

    @GetMapping("/{sessionId}/messages")
    public SessionMessagesResponse listMessages(@PathVariable Long sessionId) {
        return chatService.listMessages(sessionId);
    }
}

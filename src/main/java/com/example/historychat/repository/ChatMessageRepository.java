package com.example.historychat.repository;

import com.example.historychat.entity.ChatMessageEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, Long> {
    List<ChatMessageEntity> findBySessionIdAndStatusOrderByIdDesc(
            Long sessionId, ChatMessageEntity.MessageStatus status, Pageable pageable);

    List<ChatMessageEntity> findBySessionIdOrderByIdAsc(Long sessionId);
}

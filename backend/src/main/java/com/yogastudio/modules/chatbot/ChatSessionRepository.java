package com.yogastudio.modules.chatbot;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {
    Optional<ChatSession> findBySessionToken(String sessionToken);
    Optional<ChatSession> findFirstByChannelIgnoreCaseAndExternalUserIdOrderByLastMessageAtDesc(String channel, String externalUserId);
    List<ChatSession> findAllByOrderByLastMessageAtDesc();
    long countByStatusIgnoreCase(String status);
    long countByAssistantModeIgnoreCase(String assistantMode);
    long countByChannelIgnoreCase(String channel);
    long countByHandoffRequestedTrue();
}

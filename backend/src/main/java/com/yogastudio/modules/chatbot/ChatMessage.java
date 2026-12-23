package com.yogastudio.modules.chatbot;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(nullable = false, length = 20)
    private String sender; // USER, BOT

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(length = 50)
    private String intent;

    @Column(name = "response_source", length = 30)
    private String responseSource; // GEMINI_AI, DB_KNOWLEDGE_ENGINE, SYSTEM

    @Column(name = "suggested_items_json", columnDefinition = "TEXT")
    private String suggestedItemsJson;

    @Column(name = "latency_ms")
    private Integer latencyMs = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getIntent() { return intent; }
    public void setIntent(String intent) { this.intent = intent; }
    public String getResponseSource() { return responseSource; }
    public void setResponseSource(String responseSource) { this.responseSource = responseSource; }
    public String getSuggestedItemsJson() { return suggestedItemsJson; }
    public void setSuggestedItemsJson(String suggestedItemsJson) { this.suggestedItemsJson = suggestedItemsJson; }
    public Integer getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Integer latencyMs) { this.latencyMs = latencyMs; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

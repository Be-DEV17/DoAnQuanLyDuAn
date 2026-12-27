package com.yogastudio.modules.chatbot;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_sessions")
public class ChatSession {

    public static final String MODE_CUSTOMER = "CUSTOMER";
    public static final String MODE_ADMIN = "ADMIN";
    public static final String CHANNEL_WEB_WIDGET = "WEB_WIDGET";
    public static final String CHANNEL_MESSENGER = "MESSENGER";
    public static final String CHANNEL_ZALO_OA = "ZALO_OA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_token", nullable = false, unique = true, length = 64)
    private String sessionToken;

    @Column(name = "assistant_mode", nullable = false, length = 20)
    private String assistantMode = MODE_CUSTOMER;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "actor_role", length = 40)
    private String actorRole;

    @Column(name = "visitor_name", length = 120)
    private String visitorName;

    @Column(name = "visitor_contact", length = 160)
    private String visitorContact;

    @Column(nullable = false, length = 30)
    private String channel = CHANNEL_WEB_WIDGET;

    @Column(name = "external_user_id", length = 120)
    private String externalUserId;

    @Column(name = "handoff_requested", nullable = false)
    private boolean handoffRequested = false;

    @Column(name = "assigned_staff_id")
    private Long assignedStaffId;

    @Column(nullable = false, length = 30)
    private String status = "OPEN"; // OPEN, HANDOFF_REQUESTED, LEAD_CAPTURED, CLOSED

    @Column(name = "lead_id")
    private Long leadId;

    @Column(name = "message_count", nullable = false)
    private Integer messageCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "last_message_at", nullable = false)
    private LocalDateTime lastMessageAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }
    public String getAssistantMode() { return assistantMode; }
    public void setAssistantMode(String assistantMode) { this.assistantMode = assistantMode; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getActorRole() { return actorRole; }
    public void setActorRole(String actorRole) { this.actorRole = actorRole; }
    public String getVisitorName() { return visitorName; }
    public void setVisitorName(String visitorName) { this.visitorName = visitorName; }
    public String getVisitorContact() { return visitorContact; }
    public void setVisitorContact(String visitorContact) { this.visitorContact = visitorContact; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getExternalUserId() { return externalUserId; }
    public void setExternalUserId(String externalUserId) { this.externalUserId = externalUserId; }
    public boolean isHandoffRequested() { return handoffRequested; }
    public void setHandoffRequested(boolean handoffRequested) { this.handoffRequested = handoffRequested; }
    public Long getAssignedStaffId() { return assignedStaffId; }
    public void setAssignedStaffId(Long assignedStaffId) { this.assignedStaffId = assignedStaffId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getLeadId() { return leadId; }
    public void setLeadId(Long leadId) { this.leadId = leadId; }
    public Integer getMessageCount() { return messageCount; }
    public void setMessageCount(Integer messageCount) { this.messageCount = messageCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getLastMessageAt() { return lastMessageAt; }
    public void setLastMessageAt(LocalDateTime lastMessageAt) { this.lastMessageAt = lastMessageAt; }
}

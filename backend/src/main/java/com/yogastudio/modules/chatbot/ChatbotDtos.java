package com.yogastudio.modules.chatbot;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public class ChatbotDtos {

    public record SendMessageRequest(
            String sessionToken,
            @NotBlank(message = "Nội dung tin nhắn không được để trống")
            @Size(max = 1000, message = "Tin nhắn tối đa 1000 ký tự")
            String message,
            String currentPage
    ) {}

    public record RecommendedItem(
            String type,        // CLASS, COURSE, SCHEDULE, INSTRUCTOR, PAGE, ADMIN_TAB
            Long id,
            String title,
            String subtitle,
            String priceDisplay,
            String url
    ) {}

    public record ChatMessageDto(
            Long id,
            String sender,
            String content,
            String intent,
            String responseSource,
            List<RecommendedItem> recommendedItems,
            Integer latencyMs,
            LocalDateTime createdAt
    ) {}

    public record ChatReplyResponse(
            String sessionToken,
            String assistantMode,
            String actorRole,
            ChatMessageDto botMessage,
            List<String> quickReplies,
            boolean showLeadCapture,
            String status
    ) {}

    public record SuggestionsResponse(
            String assistantMode,
            String actorRole,
            String welcomeMessage,
            List<String> quickReplies,
            boolean geminiConfigured
    ) {}

    public record CaptureLeadRequest(
            String sessionToken,
            @NotBlank(message = "Họ tên không được để trống") String fullName,
            @Email(message = "Email không đúng định dạng") String email,
            String phone,
            String interest,
            String message
    ) {}

    public record CaptureLeadResponse(
            Long leadId,
            String sessionToken,
            String status,
            String message
    ) {}

    public record SessionSummaryDto(
            Long id,
            String sessionToken,
            String assistantMode,
            String channel,
            String externalUserId,
            boolean handoffRequested,
            Long assignedStaffId,
            Long userId,
            String actorRole,
            String visitorName,
            String visitorContact,
            String status,
            Long leadId,
            Integer messageCount,
            String lastMessagePreview,
            LocalDateTime createdAt,
            LocalDateTime lastMessageAt
    ) {}

    public record SessionDetailDto(
            Long id,
            String sessionToken,
            String assistantMode,
            String channel,
            String externalUserId,
            boolean handoffRequested,
            Long assignedStaffId,
            Long userId,
            String actorRole,
            String visitorName,
            String visitorContact,
            String status,
            Long leadId,
            Integer messageCount,
            LocalDateTime createdAt,
            LocalDateTime lastMessageAt,
            List<ChatMessageDto> messages
    ) {}

    public record FaqUpsertRequest(
            @NotBlank(message = "Danh mục FAQ không được để trống") String category,
            @NotBlank(message = "Câu hỏi không được để trống") @Size(max = 300) String question,
            @Size(max = 500) String keywords,
            @NotBlank(message = "Câu trả lời không được để trống") String answer,
            @Size(max = 120) String actionLabel,
            @Size(max = 255) String actionUrl,
            Integer priority,
            Boolean active
    ) {}

    public record ChatbotStatsDto(
            long totalSessions,
            long customerSessions,
            long adminSessions,
            long totalMessages,
            long leadsCaptured,
            long activeFaqs,
            long geminiReplies,
            long fallbackReplies,
            boolean geminiConfigured
    ) {}
}

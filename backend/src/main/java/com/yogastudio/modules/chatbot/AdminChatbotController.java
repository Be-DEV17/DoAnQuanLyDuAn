package com.yogastudio.modules.chatbot;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/chatbot")
@Tag(name = "12. Admin AI Copilot & Quản trị Chatbot / FAQ (RBAC Backoffice)")
public class AdminChatbotController {

    private final ChatbotService chatbotService;

    public AdminChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    // ==================== ADMIN AI COPILOT (ALL BACKOFFICE ROLES, SCOPED BY ROLE) ====================

    @GetMapping("/assistant/suggestions")
    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','COURSE_MANAGER','CONSULTANT','CONTENT_EDITOR','INSTRUCTOR')")
    @Operation(summary = "Lấy gợi ý Admin AI Copilot theo đúng vai trò quản trị đang đăng nhập")
    public ApiResponse<ChatbotDtos.SuggestionsResponse> adminSuggestions(
            @AuthenticationPrincipal AuthPrincipal actor) {
        return ApiResponse.ok(chatbotService.getAdminSuggestions(actor));
    }

    @PostMapping("/assistant/message")
    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','COURSE_MANAGER','CONSULTANT','CONTENT_EDITOR','INSTRUCTOR')")
    @Operation(summary = "Chat với Admin AI Copilot (dữ liệu vận hành lọc chặt theo RBAC của từng vai trò)")
    public ApiResponse<ChatbotDtos.ChatReplyResponse> sendAdminMessage(
            @AuthenticationPrincipal AuthPrincipal actor,
            @Valid @RequestBody ChatbotDtos.SendMessageRequest req) {
        return ApiResponse.ok(chatbotService.sendAdminMessage(actor, req));
    }

    @GetMapping("/assistant/sessions/{sessionToken}")
    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','COURSE_MANAGER','CONSULTANT','CONTENT_EDITOR','INSTRUCTOR')")
    @Operation(summary = "Lấy lại lịch sử phiên Admin AI Copilot của chính nhân sự (hoặc ADMIN)")
    public ApiResponse<ChatbotDtos.SessionDetailDto> getAdminAssistantSession(
            @PathVariable String sessionToken,
            @AuthenticationPrincipal AuthPrincipal actor) {
        return ApiResponse.ok(chatbotService.getAdminAssistantSession(sessionToken, actor));
    }

    // ==================== CHATBOT ANALYTICS, SESSIONS & FAQ KNOWLEDGE BASE ====================

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','CONTENT_EDITOR')")
    @Operation(summary = "Thống kê tổng quan hoạt động Chatbot AI (phiên khách hàng, phiên admin, Lead, FAQ)")
    public ApiResponse<ChatbotDtos.ChatbotStatsDto> stats() {
        return ApiResponse.ok(chatbotService.getStats());
    }

    @GetMapping("/sessions")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','CONTENT_EDITOR')")
    @Operation(summary = "Danh sách lịch sử phiên hội thoại Chatbot (lọc theo chế độ, kênh, chuyển tiếp nhân viên, trạng thái)")
    public ApiResponse<List<ChatbotDtos.SessionSummaryDto>> sessions(
            @AuthenticationPrincipal AuthPrincipal actor,
            @RequestParam(required = false) String assistantMode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) Boolean handoffOnly,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(chatbotService.searchSessions(actor, assistantMode, status, channel, handoffOnly, keyword));
    }

    @GetMapping("/sessions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','CONTENT_EDITOR')")
    @Operation(summary = "Xem chi tiết toàn bộ tin nhắn của một phiên hội thoại Chatbot")
    public ApiResponse<ChatbotDtos.SessionDetailDto> sessionDetail(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id) {
        return ApiResponse.ok(chatbotService.getAdminSessionById(actor, id));
    }

    @GetMapping("/faqs")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','CONTENT_EDITOR')")
    @Operation(summary = "Danh sách toàn bộ mục FAQ trong kho tri thức Chatbot")
    public ApiResponse<List<ChatbotFaq>> listFaqs() {
        return ApiResponse.ok(chatbotService.listAllFaqs());
    }

    @PostMapping("/faqs")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','CONTENT_EDITOR')")
    @Operation(summary = "Thêm mục FAQ mới vào kho tri thức Chatbot")
    public ApiResponse<ChatbotFaq> createFaq(
            @AuthenticationPrincipal AuthPrincipal actor,
            @Valid @RequestBody ChatbotDtos.FaqUpsertRequest req) {
        return ApiResponse.ok(chatbotService.createFaq(actor, req), "Thêm FAQ Chatbot thành công");
    }

    @PutMapping("/faqs/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','CONTENT_EDITOR')")
    @Operation(summary = "Cập nhật mục FAQ trong kho tri thức Chatbot")
    public ApiResponse<ChatbotFaq> updateFaq(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @Valid @RequestBody ChatbotDtos.FaqUpsertRequest req) {
        return ApiResponse.ok(chatbotService.updateFaq(actor, id, req), "Cập nhật FAQ Chatbot thành công");
    }

    @DeleteMapping("/faqs/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CONTENT_EDITOR')")
    @Operation(summary = "Xóa mục FAQ khỏi kho tri thức Chatbot")
    public ApiResponse<Void> deleteFaq(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id) {
        chatbotService.deleteFaq(actor, id);
        return ApiResponse.ok(null, "Đã xóa FAQ Chatbot");
    }
}

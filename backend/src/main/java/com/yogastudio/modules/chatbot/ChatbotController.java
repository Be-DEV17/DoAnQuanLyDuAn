package com.yogastudio.modules.chatbot;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chatbot")
@Tag(name = "11. Chatbot AI Tư vấn Khách hàng (Hybrid Gemini + DB)")
public class ChatbotController {

    private final ChatbotService chatbotService;

    public ChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    @GetMapping("/suggestions")
    @Operation(summary = "Lấy lời chào & gợi ý câu hỏi nhanh cho Trợ lý Khách hàng")
    public ApiResponse<ChatbotDtos.SuggestionsResponse> suggestions(
            @AuthenticationPrincipal AuthPrincipal actor) {
        return ApiResponse.ok(chatbotService.getCustomerSuggestions(actor));
    }

    @PostMapping("/message")
    @Operation(summary = "Gửi tin nhắn cho Trợ lý AI Khách hàng (chỉ truy cập dữ liệu công khai & cá nhân của chính học viên)")
    public ApiResponse<ChatbotDtos.ChatReplyResponse> sendMessage(
            @AuthenticationPrincipal AuthPrincipal actor,
            @Valid @RequestBody ChatbotDtos.SendMessageRequest req,
            HttpServletRequest httpReq) {
        String clientIp = extractClientKey(httpReq, req.sessionToken());
        return ApiResponse.ok(chatbotService.sendCustomerMessage(actor, req, clientIp));
    }

    @GetMapping("/sessions/{sessionToken}")
    @Operation(summary = "Lấy lại lịch sử hội thoại của phiên khách hàng hiện tại")
    public ApiResponse<ChatbotDtos.SessionDetailDto> getSession(
            @PathVariable String sessionToken,
            @AuthenticationPrincipal AuthPrincipal actor) {
        return ApiResponse.ok(chatbotService.getCustomerSession(sessionToken, actor));
    }

    @PostMapping("/lead")
    @Operation(summary = "Gửi yêu cầu tư vấn (Lead) trực tiếp từ khung Chatbot")
    public ApiResponse<ChatbotDtos.CaptureLeadResponse> captureLead(
            @AuthenticationPrincipal AuthPrincipal actor,
            @Valid @RequestBody ChatbotDtos.CaptureLeadRequest req) {
        return ApiResponse.ok(chatbotService.captureLeadFromChat(actor, req),
                "Đã ghi nhận yêu cầu tư vấn từ Chatbot thành công");
    }

    private String extractClientKey(HttpServletRequest req, String sessionToken) {
        if (sessionToken != null && !sessionToken.isBlank()) {
            return "S:" + sessionToken.trim();
        }
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return "IP:" + forwarded.split(",")[0].trim();
        }
        return "IP:" + (req.getRemoteAddr() != null ? req.getRemoteAddr() : "unknown");
    }
}

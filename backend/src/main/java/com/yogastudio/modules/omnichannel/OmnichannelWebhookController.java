package com.yogastudio.modules.omnichannel;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.chatbot.ChatSession;
import com.yogastudio.modules.chatbot.ChatSessionRepository;
import com.yogastudio.modules.chatbot.ChatbotDtos;
import com.yogastudio.modules.chatbot.ChatbotService;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@Tag(name = "13. Kết nối Chatbot Đa kênh (Facebook Messenger & Zalo OA)")
public class OmnichannelWebhookController {

    private final MessengerWebhookService messengerService;
    private final ZaloOaWebhookService zaloService;
    private final ChatbotService chatbotService;
    private final ChatSessionRepository sessionRepository;
    private final SocialChannelLinkService socialLinkService;

    public OmnichannelWebhookController(MessengerWebhookService messengerService,
                                        ZaloOaWebhookService zaloService,
                                        ChatbotService chatbotService,
                                        ChatSessionRepository sessionRepository,
                                        SocialChannelLinkService socialLinkService) {
        this.messengerService = messengerService;
        this.zaloService = zaloService;
        this.chatbotService = chatbotService;
        this.sessionRepository = sessionRepository;
        this.socialLinkService = socialLinkService;
    }

    // ==================== PUBLIC SOCIAL LINKS (FACEBOOK & ZALO) ====================

    @GetMapping("/api/site/social-links")
    @Operation(summary = "Lấy liên kết Facebook & Zalo liên hệ trực tiếp cho website và khung Trợ lý AI")
    public ApiResponse<SocialChannelLinkService.SocialLinksDto> getPublicSocialLinks() {
        return ApiResponse.ok(socialLinkService.getLinks());
    }

    @GetMapping("/api/admin/omnichannel/social-links")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','CONTENT_EDITOR')")
    @Operation(summary = "Xem cấu hình liên kết Facebook & Zalo trong cổng quản trị")
    public ApiResponse<SocialChannelLinkService.SocialLinksDto> getAdminSocialLinks() {
        return ApiResponse.ok(socialLinkService.getLinks());
    }

    @PutMapping("/api/admin/omnichannel/social-links")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT')")
    @Operation(summary = "Cập nhật đường dẫn Facebook & Zalo (đồng bộ nút liên hệ cạnh Trợ lý AI và kho FAQ)")
    public ApiResponse<SocialChannelLinkService.SocialLinksDto> updateSocialLinks(
            @AuthenticationPrincipal AuthPrincipal actor,
            @RequestBody SocialChannelLinkService.UpdateSocialLinksRequest req) {
        return ApiResponse.ok(socialLinkService.updateLinks(actor, req), "Đã lưu liên kết Facebook & Zalo thành công");
    }

    // ==================== PUBLIC WEBHOOK ENDPOINTS ====================

    @GetMapping("/api/webhooks/messenger")
    @Operation(summary = "Xác minh Webhook Facebook Messenger (hub.verify_token)")
    public ResponseEntity<String> verifyMessenger(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.verify_token", required = false) String verifyToken,
            @RequestParam(name = "hub.challenge", required = false) String challenge) {
        return ResponseEntity.ok(messengerService.verifyWebhook(mode, verifyToken, challenge));
    }

    @PostMapping("/api/webhooks/messenger")
    @Operation(summary = "Nhận tin nhắn Webhook từ Facebook Messenger (xác thực X-Hub-Signature-256)")
    public ApiResponse<List<OmnichannelDtos.WebhookProcessResult>> receiveMessenger(
            @RequestBody String rawBody,
            @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature) {
        return ApiResponse.ok(messengerService.handleIncomingWebhook(rawBody, signature), "Đã xử lý sự kiện Messenger");
    }

    @PostMapping("/api/webhooks/zalo")
    @Operation(summary = "Nhận tin nhắn Webhook từ Zalo OA (xác thực X-ZEvent-Signature)")
    public ApiResponse<OmnichannelDtos.WebhookProcessResult> receiveZalo(
            @RequestBody String rawBody,
            @RequestHeader(name = "X-ZEvent-Signature", required = false) String signature) {
        return ApiResponse.ok(zaloService.handleIncomingWebhook(rawBody, signature), "Đã xử lý sự kiện Zalo OA");
    }

    // ==================== BACKOFFICE OMNICHANNEL MANAGEMENT ====================

    @GetMapping("/api/admin/omnichannel/status")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','CONTENT_EDITOR')")
    @Operation(summary = "Trạng thái kết nối các kênh nhắn tin Website, Facebook Messenger và Zalo OA")
    public ApiResponse<OmnichannelDtos.OmnichannelOverviewDto> status() {
        long messengerCount = sessionRepository.countByChannelIgnoreCase(ChatSession.CHANNEL_MESSENGER);
        long zaloCount = sessionRepository.countByChannelIgnoreCase(ChatSession.CHANNEL_ZALO_OA);
        long webCount = sessionRepository.countByChannelIgnoreCase(ChatSession.CHANNEL_WEB_WIDGET);
        long handoffAll = sessionRepository.countByHandoffRequestedTrue();

        long messengerHandoff = sessionRepository.findAllByOrderByLastMessageAtDesc().stream()
                .filter(s -> ChatSession.CHANNEL_MESSENGER.equalsIgnoreCase(s.getChannel()) && s.isHandoffRequested())
                .count();
        long zaloHandoff = sessionRepository.findAllByOrderByLastMessageAtDesc().stream()
                .filter(s -> ChatSession.CHANNEL_ZALO_OA.equalsIgnoreCase(s.getChannel()) && s.isHandoffRequested())
                .count();

        OmnichannelDtos.ChannelStatusDto fb = new OmnichannelDtos.ChannelStatusDto(
                ChatSession.CHANNEL_MESSENGER,
                messengerService.isLiveConfigured(),
                "/api/webhooks/messenger",
                messengerCount,
                messengerHandoff,
                null
        );
        OmnichannelDtos.ChannelStatusDto zalo = new OmnichannelDtos.ChannelStatusDto(
                ChatSession.CHANNEL_ZALO_OA,
                zaloService.isLiveConfigured(),
                "/api/webhooks/zalo",
                zaloCount,
                zaloHandoff,
                zaloService.getTokenExpiry().orElse(null)
        );
        return ApiResponse.ok(new OmnichannelDtos.OmnichannelOverviewDto(fb, zalo, webCount, handoffAll));
    }

    @PostMapping("/api/admin/omnichannel/test-message")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT')")
    @Operation(summary = "Gửi tin nhắn kiểm tra kết nối qua luồng xử lý Facebook Messenger / Zalo OA")
    public ApiResponse<OmnichannelDtos.WebhookProcessResult> sendChannelTestMessage(
            @Valid @RequestBody OmnichannelDtos.ChannelTestMessageRequest req) {
        String ch = req.channel().trim().toUpperCase(Locale.ROOT);
        OmnichannelDtos.WebhookProcessResult result;
        if (ChatSession.CHANNEL_MESSENGER.equals(ch)) {
            result = messengerService.processSingleMessage(req.externalUserId(), req.visitorName(), req.message());
        } else if (ChatSession.CHANNEL_ZALO_OA.equals(ch)) {
            result = zaloService.processSingleMessage(req.externalUserId(), req.visitorName(), req.message());
        } else {
            throw new BusinessException("Kênh không hợp lệ (chấp nhận MESSENGER hoặc ZALO_OA)");
        }
        return ApiResponse.ok(result, "Đã xử lý tin nhắn từ kênh " + ch);
    }

    @PostMapping("/api/admin/omnichannel/sessions/{id}/reply")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT')")
    @Operation(summary = "Nhân viên gửi phản hồi trực tiếp cho khách hàng trong phiên hội thoại")
    public ApiResponse<Map<String, Object>> staffReply(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @Valid @RequestBody OmnichannelDtos.StaffReplyRequest req) {
        ChatSession session = sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên hội thoại"));
        ChatbotDtos.ChatMessageDto saved = chatbotService.replyAsStaff(actor, id, req.message());

        String delivery = "WEB_IN_APP";
        if (ChatSession.CHANNEL_MESSENGER.equalsIgnoreCase(session.getChannel()) && session.getExternalUserId() != null) {
            delivery = messengerService.sendOutboundText(session.getExternalUserId(), req.message());
        } else if (ChatSession.CHANNEL_ZALO_OA.equalsIgnoreCase(session.getChannel()) && session.getExternalUserId() != null) {
            delivery = zaloService.sendOutboundText(session.getExternalUserId(), req.message());
        }
        return ApiResponse.ok(Map.of("message", saved, "deliveryStatus", delivery), "Đã gửi phản hồi tới khách hàng");
    }

    @PatchMapping("/api/admin/omnichannel/sessions/{id}/handoff")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT')")
    @Operation(summary = "Nhận xử lý chuyển tiếp nhân viên hoặc cập nhật trạng thái phiên hội thoại")
    public ApiResponse<ChatbotDtos.SessionSummaryDto> updateHandoff(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @RequestBody OmnichannelDtos.HandoffUpdateRequest req) {
        return ApiResponse.ok(
                chatbotService.updateHandoff(actor, id, req.assignToMe(), req.status()),
                "Đã cập nhật trạng thái hội thoại"
        );
    }

    @PutMapping("/api/admin/omnichannel/zalo/token")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cập nhật Access Token / Refresh Token cho Zalo OA")
    public ApiResponse<Map<String, Object>> updateZaloToken(@RequestBody OmnichannelDtos.UpdateZaloTokenRequest req) {
        ChannelToken token = zaloService.saveOrUpdateToken(req.accessToken(), req.refreshToken(), req.expiresInSeconds());
        return ApiResponse.ok(Map.of(
                "channel", token.getChannel(),
                "expiresAt", token.getExpiresAt() != null ? token.getExpiresAt().toString() : "",
                "updatedAt", token.getUpdatedAt().toString()
        ), "Đã lưu cấu hình token Zalo OA");
    }
}

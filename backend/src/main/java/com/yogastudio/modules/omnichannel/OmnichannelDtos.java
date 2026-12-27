package com.yogastudio.modules.omnichannel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class OmnichannelDtos {

    public record ChannelStatusDto(
            String channel,
            boolean liveTokenConfigured,
            String webhookPath,
            long totalSessions,
            long handoffPendingCount,
            LocalDateTime tokenExpiresAt
    ) {}

    public record OmnichannelOverviewDto(
            ChannelStatusDto messenger,
            ChannelStatusDto zaloOa,
            long webSessions,
            long totalHandoffPending
    ) {}

    public record ChannelTestMessageRequest(
            @NotBlank(message = "Kênh nhắn tin không được để trống") String channel,
            @NotBlank(message = "Mã người gửi không được để trống") String externalUserId,
            String visitorName,
            @NotBlank(message = "Nội dung tin nhắn không được để trống") @Size(max = 1000) String message
    ) {}

    public record WebhookProcessResult(
            String channel,
            Long sessionId,
            String sessionToken,
            String externalUserId,
            String replyText,
            String responseSource,
            boolean handoffRequested,
            String deliveryStatus
    ) {}

    public record StaffReplyRequest(
            @NotBlank(message = "Nội dung phản hồi không được để trống") @Size(max = 1500) String message
    ) {}

    public record HandoffUpdateRequest(
            Boolean assignToMe,
            String status
    ) {}

    public record UpdateZaloTokenRequest(
            String accessToken,
            String refreshToken,
            Integer expiresInSeconds
    ) {}
}

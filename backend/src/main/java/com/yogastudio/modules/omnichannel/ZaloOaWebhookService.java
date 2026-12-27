package com.yogastudio.modules.omnichannel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yogastudio.common.BusinessException;
import com.yogastudio.config.AppProperties;
import com.yogastudio.modules.chatbot.ChatSession;
import com.yogastudio.modules.chatbot.ChatbotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

@Service
public class ZaloOaWebhookService {

    private static final Logger log = LoggerFactory.getLogger(ZaloOaWebhookService.class);

    private final AppProperties appProperties;
    private final ChatbotService chatbotService;
    private final ChannelTokenRepository tokenRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public ZaloOaWebhookService(AppProperties appProperties,
                                ChatbotService chatbotService,
                                ChannelTokenRepository tokenRepository,
                                ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.chatbotService = chatbotService;
        this.tokenRepository = tokenRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    }

    public boolean verifySignature(String appId, String rawBody, String timestamp, String signatureHeader) {
        String secret = appProperties.getOmnichannel().getZalo().getOaSecretKey();
        if (secret == null || secret.isBlank()) return true;
        if (signatureHeader == null || signatureHeader.isBlank()) return false;

        String provided = signatureHeader.startsWith("mac=")
                ? signatureHeader.substring("mac=".length()).trim()
                : signatureHeader.trim();
        String expected = computeZaloMac(appId, rawBody, timestamp, secret);
        return MessageDigest.isEqual(
                provided.toLowerCase().getBytes(StandardCharsets.UTF_8),
                expected.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public String computeZaloMac(String appId, String rawBody, String timestamp, String secret) {
        try {
            String data = (appId == null ? "" : appId)
                    + (rawBody == null ? "" : rawBody)
                    + (timestamp == null ? "" : timestamp)
                    + (secret == null ? "" : secret);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể tính chữ ký Zalo OA MAC", ex);
        }
    }

    public OmnichannelDtos.WebhookProcessResult handleIncomingWebhook(String rawBody, String signatureHeader) {
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String appId = root.path("app_id").asText(appProperties.getOmnichannel().getZalo().getAppId());
            String timestamp = root.path("timestamp").asText("");
            if (!verifySignature(appId, rawBody, timestamp, signatureHeader)) {
                throw new BusinessException("Chữ ký X-ZEvent-Signature không hợp lệ", HttpStatus.UNAUTHORIZED);
            }

            String eventName = root.path("event_name").asText("");
            if (!"user_send_text".equalsIgnoreCase(eventName)) {
                return new OmnichannelDtos.WebhookProcessResult(
                        ChatSession.CHANNEL_ZALO_OA, null, null,
                        root.path("sender").path("id").asText(""),
                        "", "IGNORED", false, "EVENT_IGNORED"
                );
            }

            String senderId = root.path("sender").path("id").asText("");
            String senderName = root.path("sender").path("name").asText("");
            String text = root.path("message").path("text").asText("");
            if (senderId.isBlank() || text.isBlank()) {
                throw new BusinessException("Thiếu mã người gửi hoặc nội dung tin nhắn Zalo OA", HttpStatus.BAD_REQUEST);
            }
            return processSingleMessage(senderId, senderName, text);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Payload Zalo OA không hợp lệ: " + ex.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    public OmnichannelDtos.WebhookProcessResult processSingleMessage(String zaloUserId, String visitorName, String text) {
        ChatbotService.ExternalMessageOutcome outcome = chatbotService.processExternalChannelMessage(
                ChatSession.CHANNEL_ZALO_OA, zaloUserId, visitorName, text
        );
        String deliveryStatus = sendOutboundText(zaloUserId, outcome.botMessage().getContent());
        return new OmnichannelDtos.WebhookProcessResult(
                ChatSession.CHANNEL_ZALO_OA,
                outcome.session().getId(),
                outcome.session().getSessionToken(),
                zaloUserId,
                outcome.botMessage().getContent(),
                outcome.botMessage().getResponseSource(),
                outcome.handoffRequested(),
                deliveryStatus
        );
    }

    @Transactional
    public ChannelToken saveOrUpdateToken(String accessToken, String refreshToken, Integer expiresInSeconds) {
        ChannelToken token = tokenRepository.findByChannelIgnoreCase(ChatSession.CHANNEL_ZALO_OA)
                .orElseGet(() -> {
                    ChannelToken t = new ChannelToken();
                    t.setChannel(ChatSession.CHANNEL_ZALO_OA);
                    return t;
                });
        if (accessToken != null && !accessToken.isBlank()) {
            token.setAccessToken(accessToken.trim());
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            token.setRefreshToken(refreshToken.trim());
        }
        if (expiresInSeconds != null && expiresInSeconds > 0) {
            token.setExpiresAt(LocalDateTime.now().plusSeconds(expiresInSeconds));
        }
        return tokenRepository.save(token);
    }

    public Optional<LocalDateTime> getTokenExpiry() {
        return tokenRepository.findByChannelIgnoreCase(ChatSession.CHANNEL_ZALO_OA)
                .map(ChannelToken::getExpiresAt);
    }

    public String resolveActiveAccessToken() {
        Optional<ChannelToken> stored = tokenRepository.findByChannelIgnoreCase(ChatSession.CHANNEL_ZALO_OA);
        if (stored.isPresent()) {
            ChannelToken t = stored.get();
            if (t.getAccessToken() != null && !t.getAccessToken().isBlank()
                    && (t.getExpiresAt() == null || t.getExpiresAt().isAfter(LocalDateTime.now().plusMinutes(5)))) {
                return t.getAccessToken();
            }
            if (t.getRefreshToken() != null && !t.getRefreshToken().isBlank()) {
                Optional<String> refreshed = refreshAccessToken(t.getRefreshToken());
                if (refreshed.isPresent()) return refreshed.get();
            }
        }
        String envToken = appProperties.getOmnichannel().getZalo().getAccessToken();
        if (envToken != null && !envToken.isBlank()) {
            return envToken.trim();
        }
        return "";
    }

    private Optional<String> refreshAccessToken(String refreshToken) {
        AppProperties.Omnichannel.Zalo cfg = appProperties.getOmnichannel().getZalo();
        if (cfg.getAppId() == null || cfg.getAppId().isBlank()
                || cfg.getOaSecretKey() == null || cfg.getOaSecretKey().isBlank()) {
            return Optional.empty();
        }
        try {
            String form = "refresh_token=" + URLEncoder.encode(refreshToken, StandardCharsets.UTF_8)
                    + "&app_id=" + URLEncoder.encode(cfg.getAppId(), StandardCharsets.UTF_8)
                    + "&grant_type=refresh_token";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(cfg.getOauthUrl()))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("secret_key", cfg.getOaSecretKey())
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode node = objectMapper.readTree(response.body());
                String newAccess = node.path("access_token").asText("");
                String newRefresh = node.path("refresh_token").asText(refreshToken);
                int expiresIn = node.path("expires_in").asInt(90000);
                if (!newAccess.isBlank()) {
                    saveOrUpdateToken(newAccess, newRefresh, expiresIn);
                    return Optional.of(newAccess);
                }
            }
        } catch (Exception ex) {
            log.warn("Zalo OA token refresh failed: {}", ex.getMessage());
        }
        return Optional.empty();
    }

    public String sendOutboundText(String zaloUserId, String replyText) {
        String token = resolveActiveAccessToken();
        if (token.isBlank()) {
            log.info("[ZALO-OA-OUTBOX] userId={} | replyLen={}", zaloUserId, replyText != null ? replyText.length() : 0);
            return "RECORDED_LOCAL";
        }
        try {
            Map<String, Object> body = Map.of(
                    "recipient", Map.of("user_id", zaloUserId),
                    "message", Map.of("text", replyText)
            );
            String json = objectMapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(appProperties.getOmnichannel().getZalo().getApiUrl()))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .header("access_token", token)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return "DELIVERED";
            }
            log.warn("Zalo OA Send API returned HTTP {}", response.statusCode());
            return "DELIVERY_FAILED_HTTP_" + response.statusCode();
        } catch (Exception ex) {
            log.warn("Zalo OA Send API error: {}", ex.getMessage());
            return "DELIVERY_ERROR";
        }
    }

    public boolean isLiveConfigured() {
        return !resolveActiveAccessToken().isBlank();
    }
}

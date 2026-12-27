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

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Service
public class MessengerWebhookService {

    private static final Logger log = LoggerFactory.getLogger(MessengerWebhookService.class);

    private final AppProperties appProperties;
    private final ChatbotService chatbotService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public MessengerWebhookService(AppProperties appProperties,
                                   ChatbotService chatbotService,
                                   ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.chatbotService = chatbotService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    }

    public String verifyWebhook(String mode, String verifyToken, String challenge) {
        String expected = appProperties.getOmnichannel().getMessenger().getVerifyToken();
        if ("subscribe".equals(mode) && expected != null && expected.equals(verifyToken)) {
            return challenge != null ? challenge : "";
        }
        throw new BusinessException("Xác minh Messenger Webhook thất bại (Verify Token không hợp lệ)", HttpStatus.FORBIDDEN);
    }

    public boolean verifySignature(String rawBody, String signatureHeader) {
        String secret = appProperties.getOmnichannel().getMessenger().getAppSecret();
        if (secret == null || secret.isBlank()) return true;
        if (signatureHeader == null || !signatureHeader.startsWith("sha256=")) return false;
        String providedHex = signatureHeader.substring("sha256=".length()).trim();
        String expectedHex = computeHmacSha256Hex(rawBody, secret);
        return MessageDigest.isEqual(
                providedHex.toLowerCase().getBytes(StandardCharsets.UTF_8),
                expectedHex.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public String computeHmacSha256Hex(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal((payload == null ? "" : payload).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể tính chữ ký HMAC-SHA256", ex);
        }
    }

    public List<OmnichannelDtos.WebhookProcessResult> handleIncomingWebhook(String rawBody, String signatureHeader) {
        if (!verifySignature(rawBody, signatureHeader)) {
            throw new BusinessException("Chữ ký X-Hub-Signature-256 không hợp lệ", HttpStatus.UNAUTHORIZED);
        }
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            List<OmnichannelDtos.WebhookProcessResult> results = new ArrayList<>();
            JsonNode entries = root.path("entry");
            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode messagingList = entry.path("messaging");
                    if (messagingList.isArray()) {
                        for (JsonNode event : messagingList) {
                            String senderId = event.path("sender").path("id").asText("");
                            String senderName = event.path("sender").path("name").asText("");
                            JsonNode messageNode = event.path("message");
                            if (senderId.isBlank() || messageNode.isMissingNode() || messageNode.path("is_echo").asBoolean(false)) {
                                continue;
                            }
                            String text = messageNode.path("text").asText("");
                            if (text.isBlank()) continue;
                            results.add(processSingleMessage(senderId, senderName, text));
                        }
                    }
                }
            }
            return results;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Payload Facebook Messenger không hợp lệ: " + ex.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    public OmnichannelDtos.WebhookProcessResult processSingleMessage(String psid, String visitorName, String text) {
        ChatbotService.ExternalMessageOutcome outcome = chatbotService.processExternalChannelMessage(
                ChatSession.CHANNEL_MESSENGER, psid, visitorName, text
        );
        String deliveryStatus = sendOutboundText(psid, outcome.botMessage().getContent());
        return new OmnichannelDtos.WebhookProcessResult(
                ChatSession.CHANNEL_MESSENGER,
                outcome.session().getId(),
                outcome.session().getSessionToken(),
                psid,
                outcome.botMessage().getContent(),
                outcome.botMessage().getResponseSource(),
                outcome.handoffRequested(),
                deliveryStatus
        );
    }

    public String sendOutboundText(String psid, String replyText) {
        AppProperties.Omnichannel.Messenger cfg = appProperties.getOmnichannel().getMessenger();
        if (cfg.getPageAccessToken() == null || cfg.getPageAccessToken().isBlank()) {
            log.info("[MESSENGER-OUTBOX] psid={} | replyLen={}", psid, replyText != null ? replyText.length() : 0);
            return "RECORDED_LOCAL";
        }
        try {
            Map<String, Object> body = Map.of(
                    "recipient", Map.of("id", psid),
                    "messaging_type", "RESPONSE",
                    "message", Map.of("text", replyText)
            );
            String json = objectMapper.writeValueAsString(body);
            URI uri = URI.create(cfg.getGraphApiUrl() + "?access_token=" + cfg.getPageAccessToken().trim());
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return "DELIVERED";
            }
            log.warn("Facebook Graph Send API returned HTTP {}", response.statusCode());
            return "DELIVERY_FAILED_HTTP_" + response.statusCode();
        } catch (Exception ex) {
            log.warn("Facebook Graph Send API error: {}", ex.getMessage());
            return "DELIVERY_ERROR";
        }
    }

    public boolean isLiveConfigured() {
        String token = appProperties.getOmnichannel().getMessenger().getPageAccessToken();
        return token != null && !token.isBlank();
    }
}

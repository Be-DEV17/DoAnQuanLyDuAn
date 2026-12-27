package com.yogastudio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yogastudio.config.AppProperties;
import com.yogastudio.modules.chatbot.ChatbotService;
import com.yogastudio.modules.chatbot.GeminiChatClient;
import com.yogastudio.modules.omnichannel.MessengerWebhookService;
import com.yogastudio.modules.omnichannel.ZaloOaWebhookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OmnichannelAndSocialLinksIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private AppProperties appProperties;
    @Autowired private MessengerWebhookService messengerWebhookService;
    @Autowired private ZaloOaWebhookService zaloOaWebhookService;
    @Autowired private ChatbotService chatbotService;

    @MockBean
    private GeminiChatClient geminiChatClient;

    @BeforeEach
    void resetMock() {
        when(geminiChatClient.isConfigured()).thenReturn(false);
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = mapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
        return root.path("data").path("accessToken").asText();
    }

    @Test
    void messengerWebhook_verifyTokenHmacHandoffAndPiiMasking() throws Exception {
        String masked = chatbotService.maskSensitiveData("Lien he 0909123456 hoac user@example.com CCCD 079200012345");
        assertFalse(masked.contains("0909123456"));
        assertFalse(masked.contains("user@example.com"));
        assertFalse(masked.contains("079200012345"));

        String verifyToken = appProperties.getOmnichannel().getMessenger().getVerifyToken();
        mockMvc.perform(get("/api/webhooks/messenger")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "bad-token")
                        .param("hub.challenge", "ok"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/webhooks/messenger")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", verifyToken)
                        .param("hub.challenge", "challenge-ok"))
                .andExpect(status().isOk())
                .andExpect(content().string("challenge-ok"));

        String payload = mapper.writeValueAsString(Map.of(
                "object", "page",
                "entry", List.of(Map.of(
                        "id", "page-001",
                        "messaging", List.of(Map.of(
                                "sender", Map.of("id", "fb-psid-101", "name", "Le Minh Anh"),
                                "message", Map.of("text", "Cho minh xem lich lop Yoga tuan nay")
                        ))
                ))
        ));
        mockMvc.perform(post("/api/webhooks/messenger")
                        .header("X-Hub-Signature-256", "sha256=invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());

        String sig = "sha256=" + messengerWebhookService.computeHmacSha256Hex(
                payload, appProperties.getOmnichannel().getMessenger().getAppSecret());
        mockMvc.perform(post("/api/webhooks/messenger")
                        .header("X-Hub-Signature-256", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].channel").value("MESSENGER"))
                .andExpect(jsonPath("$.data[0].handoffRequested").value(false));

        String handoffPayload = mapper.writeValueAsString(Map.of(
                "object", "page",
                "entry", List.of(Map.of(
                        "id", "page-001",
                        "messaging", List.of(Map.of(
                                "sender", Map.of("id", "fb-psid-101"),
                                "message", Map.of("text", "Minh bi chan thuong thoat vi dia dem, can gap nhan vien ho tro")
                        ))
                ))
        ));
        String handoffSig = "sha256=" + messengerWebhookService.computeHmacSha256Hex(
                handoffPayload, appProperties.getOmnichannel().getMessenger().getAppSecret());
        mockMvc.perform(post("/api/webhooks/messenger")
                        .header("X-Hub-Signature-256", handoffSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(handoffPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].handoffRequested").value(true));
    }

    @Test
    void zaloWebhookAndDynamicSocialLinks_return200OkAndSyncChatbot() throws Exception {
        String appId = appProperties.getOmnichannel().getZalo().getAppId();
        String ts = "1735000000000";
        String payload = mapper.writeValueAsString(Map.of(
                "app_id", appId,
                "timestamp", ts,
                "event_name", "user_send_text",
                "sender", Map.of("id", "zalo-uid-202", "name", "Pham Gia Huy"),
                "message", Map.of("text", "Co ma khuyen mai nao khong?")
        ));
        String mac = "mac=" + zaloOaWebhookService.computeZaloMac(
                appId, payload, ts, appProperties.getOmnichannel().getZalo().getOaSecretKey());

        MvcResult zaloRes = mockMvc.perform(post("/api/webhooks/zalo")
                        .header("X-ZEvent-Signature", mac)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channel").value("ZALO_OA"))
                .andReturn();
        long sessionId = mapper.readTree(zaloRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("sessionId").asLong();

        String consultantToken = login("consultant@yogadaily.vn", "Yoga@123");
        mockMvc.perform(post("/api/admin/omnichannel/sessions/" + sessionId + "/reply")
                        .header("Authorization", "Bearer " + consultantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Chao ban, dung ma YOGA20 nhe!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message.sender").value("STAFF"));

        // Dynamic Social Links GET & PUT + Chatbot response verification
        mockMvc.perform(put("/api/admin/omnichannel/social-links")
                        .header("Authorization", "Bearer " + consultantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "facebookUrl", "https://www.facebook.com/thanh.phuc.930603",
                                "zaloUrl", "https://zalo.me/0909123456"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.facebookUrl").value("https://www.facebook.com/thanh.phuc.930603"))
                .andExpect(jsonPath("$.data.zaloUrl").value("https://zalo.me/0909123456"));

        mockMvc.perform(get("/api/site/social-links"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.facebookUrl").value("https://www.facebook.com/thanh.phuc.930603"));

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Cho minh xin link facebook"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.content", containsString("https://www.facebook.com/thanh.phuc.930603")));
    }
}

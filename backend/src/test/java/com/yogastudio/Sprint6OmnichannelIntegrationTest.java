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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
class Sprint6OmnichannelIntegrationTest {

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
    void messengerWebhook_verifyTokenSignatureHandoffAndPiiMasking() throws Exception {
        // 1. Verify PII masking utility
        String masked = chatbotService.maskSensitiveData("Liên hệ tôi qua 0909123456 hoặc test.user@example.com CCCD 079200012345");
        assertFalse(masked.contains("0909123456"));
        assertFalse(masked.contains("test.user@example.com"));
        assertFalse(masked.contains("079200012345"));

        // 2. Messenger GET verification
        String verifyToken = appProperties.getOmnichannel().getMessenger().getVerifyToken();
        mockMvc.perform(get("/api/webhooks/messenger")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "wrong-token")
                        .param("hub.challenge", "challenge-123"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/webhooks/messenger")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", verifyToken)
                        .param("hub.challenge", "challenge-123"))
                .andExpect(status().isOk())
                .andExpect(content().string("challenge-123"));

        // 3. Messenger POST with bad signature -> 401
        String payload = mapper.writeValueAsString(Map.of(
                "object", "page",
                "entry", List.of(Map.of(
                        "id", "page-001",
                        "messaging", List.of(Map.of(
                                "sender", Map.of("id", "fb-psid-101", "name", "Lê Minh Anh"),
                                "message", Map.of("text", "Cho mình xem lịch lớp Yoga tuần này")
                        ))
                ))
        ));
        mockMvc.perform(post("/api/webhooks/messenger")
                        .header("X-Hub-Signature-256", "sha256=invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());

        // 4. Messenger POST with valid HMAC signature -> 200 & grounded reply
        String sig = "sha256=" + messengerWebhookService.computeHmacSha256Hex(
                payload, appProperties.getOmnichannel().getMessenger().getAppSecret());
        mockMvc.perform(post("/api/webhooks/messenger")
                        .header("X-Hub-Signature-256", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].channel").value("MESSENGER"))
                .andExpect(jsonPath("$.data[0].externalUserId").value("fb-psid-101"))
                .andExpect(jsonPath("$.data[0].handoffRequested").value(false))
                .andExpect(jsonPath("$.data[0].replyText", not(blankOrNullString())));

        // 5. Sensitive injury query triggers staff handoff
        String handoffPayload = mapper.writeValueAsString(Map.of(
                "object", "page",
                "entry", List.of(Map.of(
                        "id", "page-001",
                        "messaging", List.of(Map.of(
                                "sender", Map.of("id", "fb-psid-101"),
                                "message", Map.of("text", "Mình bị chấn thương thoát vị đĩa đệm, muốn gặp nhân viên tư vấn trực tiếp")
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
    void zaloOaWebhook_macVerificationAndStaffReply() throws Exception {
        String appId = appProperties.getOmnichannel().getZalo().getAppId();
        String ts = "1735000000000";
        String payload = mapper.writeValueAsString(Map.of(
                "app_id", appId,
                "timestamp", ts,
                "event_name", "user_send_text",
                "sender", Map.of("id", "zalo-uid-202", "name", "Phạm Gia Huy"),
                "message", Map.of("text", "Có mã khuyến mãi giảm giá nào không?")
        ));

        mockMvc.perform(post("/api/webhooks/zalo")
                        .header("X-ZEvent-Signature", "mac=invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());

        String mac = "mac=" + zaloOaWebhookService.computeZaloMac(
                appId, payload, ts, appProperties.getOmnichannel().getZalo().getOaSecretKey());
        MvcResult res = mockMvc.perform(post("/api/webhooks/zalo")
                        .header("X-ZEvent-Signature", mac)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channel").value("ZALO_OA"))
                .andExpect(jsonPath("$.data.externalUserId").value("zalo-uid-202"))
                .andReturn();

        long sessionId = mapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("sessionId").asLong();

        String consultantToken = login("consultant@yogadaily.vn", "Yoga@123");
        mockMvc.perform(post("/api/admin/omnichannel/sessions/" + sessionId + "/reply")
                        .header("Authorization", "Bearer " + consultantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Chào bạn, hiện có mã YOGA20 giảm 20% nhé!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message.sender").value("STAFF"));

        mockMvc.perform(get("/api/admin/omnichannel/status")
                        .header("Authorization", "Bearer " + consultantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.zaloOa.totalSessions", greaterThanOrEqualTo(1)));
    }

    @Test
    void centralizedRegistrations_bookingConfirmSwitchCancelAndReminders() throws Exception {
        String adminToken = login("admin@yogadaily.vn", "Yoga@123");

        // Create a fresh OPEN schedule with capacity=2 on class 1 for clean deterministic slot testing
        MvcResult createSch1 = mockMvc.perform(post("/api/admin/schedules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "classId", 1,
                                "instructorId", 1,
                                "scheduleDate", LocalDate.now().plusDays(1).toString(),
                                "startTime", "19:00:00",
                                "endTime", "20:00:00",
                                "location", "Phòng Sen Tầng 2",
                                "learningFormat", "OFFLINE",
                                "capacity", 2,
                                "enrolledCount", 0,
                                "status", "OPEN"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long sch1Id = mapper.readTree(createSch1.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        MvcResult createSch2 = mockMvc.perform(post("/api/admin/schedules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "classId", 2,
                                "instructorId", 2,
                                "scheduleDate", LocalDate.now().plusDays(2).toString(),
                                "startTime", "18:30:00",
                                "endTime", "19:30:00",
                                "location", "Phòng Bình An",
                                "learningFormat", "OFFLINE",
                                "capacity", 5,
                                "enrolledCount", 0,
                                "status", "OPEN"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long sch2Id = mapper.readTree(createSch2.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // Staff registers member from Messenger channel
        MvcResult regRes = mockMvc.perform(post("/api/admin/registrations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "scheduleId", sch1Id,
                                "memberFullName", "Đặng Bảo Ngọc",
                                "memberEmail", "ngoc.messenger@example.com",
                                "memberPhone", "0908111222",
                                "sourceChannel", "MESSENGER",
                                "paymentMethod", "CASH",
                                "markPaid", false
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sourceChannel").value("MESSENGER"))
                .andExpect(jsonPath("$.data.enrolledCount").value(1))
                .andExpect(jsonPath("$.data.availableSlots").value(1))
                .andReturn();
        long regId = mapper.readTree(regRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // Confirm registration payment
        mockMvc.perform(patch("/api/admin/registrations/" + regId + "/confirm")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("paymentMethod", "CASH"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));

        // Run reminder dispatch (within 48h -> should send at least 1, second run idempotent -> 0)
        mockMvc.perform(post("/api/notifications/reminders/run-now?hoursAhead=48")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sentCount", greaterThanOrEqualTo(1)));

        mockMvc.perform(post("/api/notifications/reminders/run-now?hoursAhead=48")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sentCount").value(0));

        // Switch schedule from sch1 -> sch2
        mockMvc.perform(patch("/api/admin/registrations/" + regId + "/switch-schedule")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "targetScheduleId", sch2Id,
                                "reason", "Hội viên chuyển sang lớp buổi tối hôm sau"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scheduleId").value(sch2Id))
                .andExpect(jsonPath("$.data.enrolledCount").value(1));

        // Cancel registration -> releases slot back to 0/5
        mockMvc.perform(patch("/api/admin/registrations/" + regId + "/cancel")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("reason", "Bận đột xuất"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.enrolledCount").value(0));
    }

    @Test
    void memberImport_csvPreviewCommitAndPackageAlerts() throws Exception {
        String adminToken = login("admin@yogadaily.vn", "Yoga@123");

        // Download CSV and XLSX templates
        mockMvc.perform(get("/api/admin/imports/members/template?format=csv")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/imports/members/template?format=xlsx")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        String csvContent = "fullName,email,phone,courseCode,totalSessions,usedSessions,expiresAt,status\n"
                + "Võ Khánh Linh,linh.import@example.com,0913444555,ONL-BASIC-01,10,9," + LocalDate.now().plusDays(4) + ",ACTIVE\n"
                + "Lỗi Dòng,invalid-email,0900,UNKNOWN-CODE,5,9,bad-date,ACTIVE\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "members.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8));

        // Preview validates without writing
        mockMvc.perform(multipart("/api/admin/imports/members/preview").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.committed").value(false))
                .andExpect(jsonPath("$.data.totalRows").value(2))
                .andExpect(jsonPath("$.data.validRows").value(1))
                .andExpect(jsonPath("$.data.errorRows").value(1));

        // Commit imports valid row
        mockMvc.perform(multipart("/api/admin/imports/members/commit").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.committed").value(true))
                .andExpect(jsonPath("$.data.membersCreated").value(1))
                .andExpect(jsonPath("$.data.packagesUpserted").value(1));

        // Monitoring alerts detect expiring / low-session imported package and nearly-full schedules
        mockMvc.perform(get("/api/admin/monitoring/packages-and-slots")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.expiringSoonCount", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.packages[*].memberEmail", hasItem("linh.import@example.com")));
    }
}

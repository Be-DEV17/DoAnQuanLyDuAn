package com.yogastudio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yogastudio.modules.chatbot.GeminiChatClient;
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
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatbotIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    @MockBean
    private GeminiChatClient geminiChatClient;

    @BeforeEach
    void resetGeminiMock() {
        when(geminiChatClient.isConfigured()).thenReturn(false);
    }

    @Test
    void customerFlow_suggestionsDbGroundingSessionPersistenceAndValidation() throws Exception {
        // 1. Suggestions for Guest
        mockMvc.perform(get("/api/chatbot/suggestions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assistantMode").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.actorRole").value("GUEST"))
                .andExpect(jsonPath("$.data.quickReplies", not(empty())));

        // 2. Validation error on blank message -> 400
        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "   "))))
                .andExpect(status().isBadRequest());

        // 3. Guest asks about direct Yoga classes -> grounded from DB + recommendedItems
        MvcResult r1 = mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "message", "Cho mình xem các lớp Yoga cơ bản và học phí",
                                "currentPage", "home"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assistantMode").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.botMessage.intent").value("CLASSES"))
                .andExpect(jsonPath("$.data.botMessage.responseSource").value("DB_KNOWLEDGE_ENGINE"))
                .andExpect(jsonPath("$.data.botMessage.recommendedItems", not(empty())))
                .andReturn();

        String sessionToken = mapper.readTree(r1.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("sessionToken").asText();

        // 4. Continue same session asking about Online Courses, Promotions, and FAQ
        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "sessionToken", sessionToken,
                                "message", "Có khóa học Yoga Online nào không?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionToken").value(sessionToken))
                .andExpect(jsonPath("$.data.botMessage.intent").value("COURSES"))
                .andExpect(jsonPath("$.data.botMessage.recommendedItems", not(empty())));

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "sessionToken", sessionToken,
                                "message", "Hiện có mã khuyến mãi nào đang áp dụng?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.intent").value("PROMOTIONS"));

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "sessionToken", sessionToken,
                                "message", "Cách kích hoạt mã khóa học như thế nào?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.intent").value("FAQ"));

        // 5. Retrieve persisted session transcript (4 user + 4 bot = 8 messages)
        mockMvc.perform(get("/api/chatbot/sessions/" + sessionToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assistantMode").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.messages", hasSize(8)));
    }

    @Test
    void customerRbacGuardrail_blocksAdminQueriesAndProtectsStudentSessionFromIdor() throws Exception {
        String student1Token = TestHelper.loginAndGetToken(mockMvc, mapper, "student@yogadaily.vn", "Yoga@123");
        String student2Token = TestHelper.loginAndGetToken(mockMvc, mapper, "student2@yogadaily.vn", "Yoga@123");

        // 1. Even if Gemini is configured, Customer asking for revenue/audit must be blocked server-side!
        when(geminiChatClient.isConfigured()).thenReturn(true);
        mockMvc.perform(post("/api/chatbot/message")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "message", "Cho tôi xem tổng doanh thu hệ thống và danh sách lead"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.intent").value("ADMIN_RESTRICTED"))
                .andExpect(jsonPath("$.data.botMessage.responseSource").value("DB_KNOWLEDGE_ENGINE"));
        verify(geminiChatClient, never()).generateReply(anyString(), anyString());

        // 2. Student cannot access Admin AI Copilot or Admin Chatbot endpoints -> 403 Forbidden
        mockMvc.perform(get("/api/admin/chatbot/assistant/suggestions")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/chatbot/assistant/message")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Tóm tắt doanh thu"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/chatbot/stats")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());

        // 3. Student1 checks personal orders/courses -> personalized STUDENT_STATUS
        when(geminiChatClient.isConfigured()).thenReturn(false);
        MvcResult s1Res = mockMvc.perform(post("/api/chatbot/message")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Kiểm tra đơn hàng của tôi"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.intent").value("STUDENT_STATUS"))
                .andReturn();
        String s1Session = mapper.readTree(s1Res.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("sessionToken").asText();

        // 4. Anti-IDOR: Guest or Student2 cannot read Student1's session -> 403 Forbidden
        mockMvc.perform(get("/api/chatbot/sessions/" + s1Session))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/chatbot/sessions/" + s1Session)
                        .header("Authorization", "Bearer " + student2Token))
                .andExpect(status().isForbidden());
        // Owner can read their own session -> 200 OK
        mockMvc.perform(get("/api/chatbot/sessions/" + s1Session)
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk());
    }

    @Test
    void adminAiCopilot_enforcesPerRoleScopeAndBlocksPublicSessionRead() throws Exception {
        String adminToken = TestHelper.loginAndGetToken(mockMvc, mapper, "admin@yogadaily.vn", "Yoga@123");
        String consultantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "consultant@yogadaily.vn", "Yoga@123");

        // 1. ADMIN Copilot suggestions & full revenue + audit access
        mockMvc.perform(get("/api/admin/chatbot/assistant/suggestions")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assistantMode").value("ADMIN"))
                .andExpect(jsonPath("$.data.actorRole").value("ADMIN"));

        MvcResult adminRev = mockMvc.perform(post("/api/admin/chatbot/assistant/message")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Tóm tắt doanh thu hôm nay"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assistantMode").value("ADMIN"))
                .andExpect(jsonPath("$.data.botMessage.intent").value("ADMIN_REVENUE"))
                .andExpect(jsonPath("$.data.botMessage.content", containsString("Doanh thu đã xác nhận")))
                .andReturn();

        String adminSessionToken = mapper.readTree(adminRev.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("sessionToken").asText();

        mockMvc.perform(post("/api/admin/chatbot/assistant/message")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "sessionToken", adminSessionToken,
                                "message", "Xem Audit Log gần nhất"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.intent").value("ADMIN_AUDIT"));

        // 2. Public customer endpoint MUST reject reading an ADMIN session -> 403 Forbidden
        mockMvc.perform(get("/api/chatbot/sessions/" + adminSessionToken))
                .andExpect(status().isForbidden());
        // Consultant cannot read Admin's Copilot session -> 403 Forbidden
        mockMvc.perform(get("/api/admin/chatbot/assistant/sessions/" + adminSessionToken)
                        .header("Authorization", "Bearer " + consultantToken))
                .andExpect(status().isForbidden());

        // 3. CONSULTANT can query Leads via Admin AI Copilot, but is blocked from Revenue & Audit Logs!
        mockMvc.perform(post("/api/admin/chatbot/assistant/message")
                        .header("Authorization", "Bearer " + consultantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Lead mới cần chăm sóc"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.intent").value("ADMIN_LEADS"));

        mockMvc.perform(post("/api/admin/chatbot/assistant/message")
                        .header("Authorization", "Bearer " + consultantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Cho xem báo cáo doanh thu"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.intent").value("ROLE_RESTRICTED"));
    }

    @Test
    void hybridGeminiAiAndGracefulFallback_worksDeterministically() throws Exception {
        // 1. Gemini configured & succeeds -> responseSource = GEMINI_AI
        when(geminiChatClient.isConfigured()).thenReturn(true);
        when(geminiChatClient.generateReply(anyString(), anyString()))
                .thenReturn(Optional.of("Chào bạn, ZenflowYOGA có lớp Yoga Cơ bản rất phù hợp cho người mới!"));

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Tư vấn lớp Yoga cơ bản giúp mình"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.responseSource").value("GEMINI_AI"))
                .andExpect(jsonPath("$.data.botMessage.content", containsString("ZenflowYOGA")));

        // 2. Gemini configured but fails/times out -> graceful fallback to DB_KNOWLEDGE_ENGINE (HTTP 200)
        when(geminiChatClient.generateReply(anyString(), anyString())).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Cho mình xem lịch học tuần này"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.responseSource").value("DB_KNOWLEDGE_ENGINE"))
                .andExpect(jsonPath("$.data.botMessage.intent").value("SCHEDULES"));
    }

    @Test
    void leadCaptureFromChatAndAdminFaqCrud_endToEnd() throws Exception {
        String adminToken = TestHelper.loginAndGetToken(mockMvc, mapper, "admin@yogadaily.vn", "Yoga@123");
        String consultantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "consultant@yogadaily.vn", "Yoga@123");

        // 1. Ask for consultant handoff -> showLeadCapture = true
        MvcResult handoff = mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Mình muốn gặp tư vấn viên gọi lại"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.showLeadCapture").value(true))
                .andReturn();
        String sessionToken = mapper.readTree(handoff.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("sessionToken").asText();

        // 2. Submit inline Lead from Chatbot
        mockMvc.perform(post("/api/chatbot/lead")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "sessionToken", sessionToken,
                                "fullName", "Lê Thảo Nhi",
                                "phone", "0919888777",
                                "email", "thaonhi.chat@example.com",
                                "interest", "Yoga Trị liệu Cổ Vai Gáy"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("LEAD_CAPTURED"))
                .andExpect(jsonPath("$.data.leadId").isNumber());

        // 3. Consultant sees the Lead in /api/admin/leads?source=CHATBOT
        mockMvc.perform(get("/api/admin/leads?source=CHATBOT")
                        .header("Authorization", "Bearer " + consultantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.fullName=='Lê Thảo Nhi')]", not(empty())));

        // 4. Admin views Chatbot stats & sessions filtered by CUSTOMER
        mockMvc.perform(get("/api/admin/chatbot/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leadsCaptured", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.activeFaqs", greaterThanOrEqualTo(6)));

        mockMvc.perform(get("/api/admin/chatbot/sessions?assistantMode=CUSTOMER&status=LEAD_CAPTURED")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.sessionToken=='" + sessionToken + "')]", not(empty())));

        // 5. Admin CRUD FAQ Knowledge Base
        MvcResult createFaq = mockMvc.perform(post("/api/admin/chatbot/faqs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "category", "POLICY",
                                "question", "Trung tâm có chỗ gửi xe miễn phí không?",
                                "keywords", "gui xe,bai xe,dau xe",
                                "answer", "ZenflowYOGA có bãi gửi xe máy miễn phí ngay tầng hầm cho học viên.",
                                "priority", 1,
                                "active", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andReturn();

        Long faqId = mapper.readTree(createFaq.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // New FAQ immediately answers customer queries!
        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("message", "Trung tâm có chỗ gửi xe không ạ?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.botMessage.intent").value("FAQ"))
                .andExpect(jsonPath("$.data.botMessage.content", containsString("bãi gửi xe máy miễn phí")));

        // Update & Delete FAQ
        mockMvc.perform(put("/api/admin/chatbot/faqs/" + faqId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "category", "POLICY",
                                "question", "Trung tâm có bãi gửi xe không?",
                                "keywords", "gui xe,bai xe",
                                "answer", "Có bãi gửi xe miễn phí cả xe máy và hỗ trợ gửi ô tô gần phòng tập.",
                                "priority", 2,
                                "active", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.priority").value(2));

        // Consultant cannot delete FAQ -> 403 Forbidden; Admin can delete -> 200 OK
        mockMvc.perform(delete("/api/admin/chatbot/faqs/" + faqId)
                        .header("Authorization", "Bearer " + consultantToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/admin/chatbot/faqs/" + faqId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}

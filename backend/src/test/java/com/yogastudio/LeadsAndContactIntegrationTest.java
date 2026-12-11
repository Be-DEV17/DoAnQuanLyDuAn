package com.yogastudio;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LeadsAndContactIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void srs24_25_27_139_publicLeadsAntiSpamDuplicateCheckAndContact() throws Exception {
        // 2.4 Đăng ký tư vấn hợp lệ
        Map<String, Object> consultReq = Map.of(
                "fullName", "Phạm Gia Huy",
                "email", "giahuy.lead@example.com",
                "phone", "0905123456",
                "interest", "Yoga Cơ bản buổi tối",
                "source", "LANDING_PAGE",
                "consentGiven", true
        );
        mockMvc.perform(post("/api/leads/consultation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(consultReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leadType").value("CONSULTATION"))
                .andExpect(jsonPath("$.data.status").value("NEW"));

        // 2.4 Chống gửi trùng liên tục (spam) -> 429 Too Many Requests
        mockMvc.perform(post("/api/leads/consultation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(consultReq)))
                .andExpect(status().isTooManyRequests());

        // 2.4 Validation lỗi (thiếu email & phone) -> 400 Bad Request
        mockMvc.perform(post("/api/leads/consultation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", "Thiếu liên hệ",
                                "interest", "Yoga Cơ bản"
                        ))))
                .andExpect(status().isBadRequest());

        // 2.5 Đăng ký khóa miễn phí 7 ngày -> SENT + log email
        Map<String, Object> free7Req = Map.of(
                "fullName", "Nguyễn Bảo Ngọc",
                "email", "baongoc.7days@example.com",
                "phone", "0908999888"
        );
        mockMvc.perform(post("/api/free-courses/7-days/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(free7Req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leadType").value("FREE_7_DAYS"))
                .andExpect(jsonPath("$.data.deliveryStatus").value("SENT"));

        // 2.5 Chống đăng ký trùng email/SĐT -> 409 Conflict
        mockMvc.perform(post("/api/free-courses/7-days/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(free7Req)))
                .andExpect(status().isConflict());

        // 2.7 Gửi yêu cầu liên hệ
        mockMvc.perform(post("/api/contacts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", "Trần Quốc Khánh",
                                "email", "khanh.contact@example.com",
                                "subject", "Hỏi lịch khai giảng Quận 1",
                                "message", "Cho mình hỏi lớp sáng 7h còn chỗ không?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leadType").value("CONTACT"));

        // 1.3.9 Gửi hồ sơ ứng tuyển tuyển dụng
        mockMvc.perform(post("/api/recruitment/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", "Lê Minh Tâm",
                                "email", "minhtam.hr@example.com",
                                "phone", "0907666555",
                                "position", "Huấn luyện viên Yoga 200h",
                                "message", "Có chứng chỉ Yoga Alliance 200h"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leadType").value("RECRUITMENT"));
    }

    @Test
    void srs218_141_consultantLeadCareAuditAndRoleSeparation() throws Exception {
        String consultantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "consultant@yogadaily.vn", "Yoga@123");
        String studentToken = TestHelper.loginAndGetToken(mockMvc, mapper, "student@yogadaily.vn", "Yoga@123");
        String accountantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "accountant@yogadaily.vn", "Yoga@123");
        String editorToken = TestHelper.loginAndGetToken(mockMvc, mapper, "editor@yogadaily.vn", "Yoga@123");
        String adminToken = TestHelper.loginAndGetToken(mockMvc, mapper, "admin@yogadaily.vn", "Yoga@123");

        // 1.4.1 Tách quyền: STUDENT, ACCOUNTANT, CONTENT_EDITOR không được truy cập Lead -> 403
        mockMvc.perform(get("/api/admin/leads").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/leads").header("Authorization", "Bearer " + accountantToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/leads").header("Authorization", "Bearer " + editorToken))
                .andExpect(status().isForbidden());

        // 2.18 Consultant lọc Lead theo loại & trạng thái
        MvcResult listRes = mockMvc.perform(get("/api/admin/leads?leadType=CONSULTATION")
                        .header("Authorization", "Bearer " + consultantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", not(empty())))
                .andReturn();
        long leadId = mapper.readTree(listRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").get(0).path("id").asLong();

        // 2.18 Consultant cập nhật trạng thái chăm sóc & ghi chú
        mockMvc.perform(patch("/api/admin/leads/" + leadId)
                        .header("Authorization", "Bearer " + consultantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "status", "QUALIFIED",
                                "careNotes", "Khách quan tâm lớp Trị liệu tối T2-4-6, hẹn gọi lại ngày mai"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("QUALIFIED"))
                .andExpect(jsonPath("$.data.careNotes", containsString("Trị liệu")));

        // Kiểm tra Audit Log ghi nhận UPDATE_LEAD
        mockMvc.perform(get("/api/admin/audit-logs?entityType=LEAD")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].action", hasItem("UPDATE_LEAD")));
    }
}

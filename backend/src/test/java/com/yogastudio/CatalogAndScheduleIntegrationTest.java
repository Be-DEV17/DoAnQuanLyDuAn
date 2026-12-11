package com.yogastudio;

import com.fasterxml.jackson.databind.JsonNode;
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
import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogAndScheduleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void srs22_23_132_138_publicInstructorsClassesSchedulesAndPromotions() throws Exception {
        // 1.3.2 Đội ngũ HLV
        mockMvc.perform(get("/api/instructors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(3)));

        // 2.2 Lớp trực tiếp công khai: ẩn DRAFT, hiện "Liên hệ", báo ngừng tuyển sinh
        mockMvc.perform(get("/api/classes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].code", not(hasItem("CLS-DRAFT"))))
                .andExpect(jsonPath("$.data[?(@.code=='CLS-TTC200')].priceDisplay", hasItem("Liên hệ")))
                .andExpect(jsonPath("$.data[?(@.code=='CLS-CLOSED')].acceptingEnrollment", hasItem(false)));

        mockMvc.perform(get("/api/classes/paged?page=0&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2));

        // 2.3 Lịch tập / lịch khai giảng
        mockMvc.perform(get("/api/schedules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].status", hasItem("OPEN")))
                .andExpect(jsonPath("$.data[*].status", hasItem("FULL")));

        // 1.3.8 & 1.3.25 Chương trình ưu đãi & kiểm tra voucher
        mockMvc.perform(get("/api/promotions/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].code", hasItem("YOGA20")));

        mockMvc.perform(get("/api/promotions/preview?code=YOGA20&amount=1000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.discountAmount").value(200000))
                .andExpect(jsonPath("$.data.finalAmount").value(800000));
    }

    @Test
    void srs217_141_courseManagerCatalogCrudVersionConflictAndRoleSeparation() throws Exception {
        String courseMgrToken = TestHelper.loginAndGetToken(mockMvc, mapper, "coursemanager@yogadaily.vn", "Yoga@123");
        String accountantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "accountant@yogadaily.vn", "Yoga@123");
        String studentToken = TestHelper.loginAndGetToken(mockMvc, mapper, "student@yogadaily.vn", "Yoga@123");
        String adminToken = TestHelper.loginAndGetToken(mockMvc, mapper, "admin@yogadaily.vn", "Yoga@123");

        // 1.4.1 Tách quyền: ACCOUNTANT & STUDENT bị chặn 403 khi quản trị lớp/lịch/ưu đãi
        mockMvc.perform(get("/api/admin/classes").header("Authorization", "Bearer " + accountantToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/schedules").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Course Manager tạo lớp học DRAFT -> kiểm tra @Version xung đột đồng thời
        MvcResult created = mockMvc.perform(post("/api/admin/classes")
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "CLS-PILATES-01",
                                "name", "Yoga & Core Cân Bằng",
                                "category", "CHUYEN_DE",
                                "level", "INTERMEDIATE",
                                "durationMinutes", 60,
                                "fee", 1400000,
                                "publishStatus", "DRAFT"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode clsNode = mapper.readTree(created.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        long clsId = clsNode.path("id").asLong();
        long v0 = clsNode.path("version").asLong();

        // Lớp DRAFT chưa lộ ra public (404)
        mockMvc.perform(get("/api/classes/" + clsId)).andExpect(status().isNotFound());

        // Cập nhật với version đúng -> xuất bản
        mockMvc.perform(put("/api/admin/classes/" + clsId)
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "CLS-PILATES-01",
                                "name", "Yoga & Core Cân Bằng (Mở bán)",
                                "category", "CHUYEN_DE",
                                "level", "INTERMEDIATE",
                                "durationMinutes", 60,
                                "fee", 1400000,
                                "publishStatus", "PUBLISHED",
                                "version", v0
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishStatus").value("PUBLISHED"));

        // Cập nhật với version cũ -> 409 Conflict
        mockMvc.perform(put("/api/admin/classes/" + clsId)
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "CLS-PILATES-01",
                                "name", "Xung đột ghi đè",
                                "category", "CHUYEN_DE",
                                "level", "INTERMEDIATE",
                                "durationMinutes", 60,
                                "fee", 1400000,
                                "publishStatus", "PUBLISHED",
                                "version", v0
                        ))))
                .andExpect(status().isConflict());

        // Tạo lịch tập & mã ưu đãi mới
        mockMvc.perform(post("/api/admin/schedules")
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "classId", clsId,
                                "scheduleDate", LocalDate.now().plusDays(3).toString(),
                                "startTime", "18:00:00",
                                "endTime", "19:00:00",
                                "location", "Cơ sở Quận 3 - Phòng An Nhiên",
                                "capacity", 18
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/promotions")
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "SUMMER15",
                                "title", "Ưu đãi Hè giảm 15%",
                                "discountType", "PERCENT",
                                "discountValue", 15,
                                "validFrom", LocalDate.now().minusDays(1).toString(),
                                "validUntil", LocalDate.now().plusDays(30).toString()
                        ))))
                .andExpect(status().isOk());

        // Kiểm tra Audit Log đã ghi nhận thao tác tạo lớp & khuyến mãi
        mockMvc.perform(get("/api/admin/audit-logs?entityType=YOGA_CLASS")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].action", hasItems("CREATE_YOGA_CLASS", "UPDATE_YOGA_CLASS")));
    }
}

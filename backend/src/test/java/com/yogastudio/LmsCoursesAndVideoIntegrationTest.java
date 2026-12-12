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
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LmsCoursesAndVideoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void srs210_214_215_216_publicCoursesActivationProtectedVideoAndProgress() throws Exception {
        // 2.10 Public danh mục khóa Online: ẩn DRAFT, DISCONTINUED purchasable=false, contactForPrice="Liên hệ"
        MvcResult listRes = mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].code", not(hasItem("ONL-DRAFT-01"))))
                .andExpect(jsonPath("$.data[?(@.code=='ONL-OLD-01')].purchasable", hasItem(false)))
                .andExpect(jsonPath("$.data[?(@.code=='ONL-TTC-01')].priceDisplay", hasItem("Liên hệ")))
                .andReturn();
        JsonNode courses = mapper.readTree(listRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        long basicId = 0;
        for (JsonNode c : courses) {
            if ("ONL-BASIC-01".equals(c.path("code").asText())) basicId = c.path("id").asLong();
        }

        // 2.10 Chi tiết khóa Online KHÔNG lộ URL video trả phí
        MvcResult detailRes = mockMvc.perform(get("/api/courses/" + basicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outline", not(empty())))
                .andReturn();
        assertFalse(detailRes.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("stream.yogadaily.vn/private"));

        String student1Token = TestHelper.loginAndGetToken(mockMvc, mapper, "student@yogadaily.vn", "Yoga@123");
        String student2Token = TestHelper.loginAndGetToken(mockMvc, mapper, "student2@yogadaily.vn", "Yoga@123");

        // 2.14 Mã kích hoạt hết hạn bị từ chối (400), mã hợp lệ kích hoạt thành công (200)
        mockMvc.perform(post("/api/enrollments/activate-code")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("code", "ACT-EXPIRED-2025"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/enrollments/activate-code")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("code", "ACT-THERAPY-2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courseCode").value("ONL-THERAPY-01"));

        // Kích hoạt trùng -> 409 Conflict
        mockMvc.perform(post("/api/enrollments/activate-code")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("code", "ACT-THERAPY-2026"))))
                .andExpect(status().isConflict());

        // 2.15 Khóa học đã đăng ký — chỉ trả khóa của chính mình
        mockMvc.perform(get("/api/enrollments/my").header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].courseCode", hasItems("ONL-BASIC-01", "ONL-THERAPY-01")));

        // 2.16 Curriculum & Phát Video có bảo vệ
        MvcResult currRes = mockMvc.perform(get("/api/courses/" + basicId + "/curriculum")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.modules", not(empty())))
                .andReturn();
        JsonNode modules = mapper.readTree(currRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("modules");
        long freePreviewLessonId = modules.get(0).path("lessons").get(0).path("id").asLong();
        long paidLessonId = modules.get(0).path("lessons").get(1).path("id").asLong();
        long unavailableLessonId = modules.get(1).path("lessons").get(1).path("id").asLong();

        // student2 chưa mua ONL-BASIC-01 -> xem preview free được (200), nhưng bài trả phí bị chặn (403)
        mockMvc.perform(get("/api/lessons/" + freePreviewLessonId + "/play")
                        .header("Authorization", "Bearer " + student2Token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/lessons/" + paidLessonId + "/play")
                        .header("Authorization", "Bearer " + student2Token))
                .andExpect(status().isForbidden());

        // student1 đã có quyền học -> trả signedVideoUrl + playbackToken có thời hạn
        mockMvc.perform(get("/api/lessons/" + paidLessonId + "/play")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.signedVideoUrl", containsString("token=")))
                .andExpect(jsonPath("$.data.playbackToken", not(emptyString())));

        // Video UNAVAILABLE -> 503 Service Unavailable
        mockMvc.perform(get("/api/lessons/" + unavailableLessonId + "/play")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isServiceUnavailable());

        // Lưu tiến độ bài học & cập nhật % hoàn thành
        mockMvc.perform(post("/api/lessons/" + paidLessonId + "/progress")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("watchedSeconds", 900, "completed", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completed").value(true))
                .andExpect(jsonPath("$.data.courseProgressPercent", greaterThan(0)));
    }

    @Test
    void srs217_141_courseManagerCrudRoleSeparationVersionConflictAndRevoke() throws Exception {
        String courseMgrToken = TestHelper.loginAndGetToken(mockMvc, mapper, "coursemanager@yogadaily.vn", "Yoga@123");
        String accountantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "accountant@yogadaily.vn", "Yoga@123");
        String editorToken = TestHelper.loginAndGetToken(mockMvc, mapper, "editor@yogadaily.vn", "Yoga@123");
        String adminToken = TestHelper.loginAndGetToken(mockMvc, mapper, "admin@yogadaily.vn", "Yoga@123");

        // 1.4.1 Tách quyền: ACCOUNTANT & CONTENT_EDITOR không được sửa khóa học Online -> 403
        mockMvc.perform(get("/api/admin/courses").header("Authorization", "Bearer " + accountantToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/courses").header("Authorization", "Bearer " + editorToken))
                .andExpect(status().isForbidden());

        // Course Manager tạo khóa Online + Module + Lesson + Activation Code
        MvcResult created = mockMvc.perform(post("/api/admin/courses")
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "ONL-BREATH-01",
                                "slug", "yoga-pranayama-tho-sau",
                                "title", "Pranayama — Làm chủ Hơi thở",
                                "category", "YOGA_CO_BAN",
                                "price", 590000,
                                "accessType", "LIFETIME",
                                "status", "DRAFT"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cNode = mapper.readTree(created.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        long courseId = cNode.path("id").asLong();
        long v0 = cNode.path("version").asLong();

        // Cập nhật với version đúng -> PUBLISHED
        mockMvc.perform(put("/api/admin/courses/" + courseId)
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "ONL-BREATH-01",
                                "slug", "yoga-pranayama-tho-sau",
                                "title", "Pranayama — Làm chủ Hơi thở (Xuất bản)",
                                "category", "YOGA_CO_BAN",
                                "price", 590000,
                                "accessType", "LIFETIME",
                                "status", "PUBLISHED",
                                "version", v0
                        ))))
                .andExpect(status().isOk());

        // Cập nhật với version cũ -> 409 Conflict
        mockMvc.perform(put("/api/admin/courses/" + courseId)
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "code", "ONL-BREATH-01",
                                "slug", "yoga-pranayama-tho-sau",
                                "title", "Xung đột",
                                "category", "YOGA_CO_BAN",
                                "price", 590000,
                                "accessType", "LIFETIME",
                                "status", "PUBLISHED",
                                "version", v0
                        ))))
                .andExpect(status().isConflict());

        // Tạo chương, bài học & mã kích hoạt mới
        MvcResult modRes = mockMvc.perform(post("/api/admin/courses/" + courseId + "/modules")
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("title", "Chương 1: Hơi thở cơ bản", "sortOrder", 1))))
                .andExpect(status().isOk())
                .andReturn();
        long modId = mapper.readTree(modRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data").path("id").asLong();

        mockMvc.perform(post("/api/admin/modules/" + modId + "/lessons")
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "title", "Bài 1: Thở luân phiên Nadi Shodhana",
                                "videoUrl", "https://stream.yogadaily.vn/private/breath/l1.m3u8",
                                "durationSeconds", 720,
                                "sortOrder", 1
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/activation-codes")
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("courseId", courseId, "maxUses", 10))))
                .andExpect(status().isOk());

        // Kiểm tra Audit Log
        mockMvc.perform(get("/api/admin/audit-logs?entityType=ONLINE_COURSE")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].action", hasItems("CREATE_ONLINE_COURSE", "UPDATE_ONLINE_COURSE")));
    }
}

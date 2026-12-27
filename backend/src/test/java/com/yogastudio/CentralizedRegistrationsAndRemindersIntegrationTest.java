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

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CentralizedRegistrationsAndRemindersIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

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
    void centralizedRegistrations_bookingConfirmSwitchCancelAndReminders() throws Exception {
        String adminToken = login("admin@yogadaily.vn", "Yoga@123");

        // Create two fresh OPEN schedules for deterministic capacity and switch-schedule testing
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

        // List registrations filtered by channel
        mockMvc.perform(get("/api/admin/registrations?sourceChannel=MESSENGER")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(1)));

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
}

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
class AuthRbacAndNotificationsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void srs28_29_registerProfileLogoutLockoutAndPasswordReset() throws Exception {
        Map<String, Object> reg = Map.of(
                "fullName", "Vũ Thùy Linh",
                "email", "thuylinh.auth@example.com",
                "password", "Yoga@2026",
                "phone", "0907111222"
        );
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(reg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("STUDENT"))
                .andReturn();
        String token = mapper.readTree(regRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("accessToken").asText();

        // Duplicate email -> 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(reg)))
                .andExpect(status().isConflict());

        // Profile GET & PUT
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("thuylinh.auth@example.com"));

        mockMvc.perform(put("/api/auth/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("fullName", "Vũ Thùy Linh Updated", "phone", "0907999888"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Vũ Thùy Linh Updated"));

        // Logout revokes JWT -> calling /me returns 401
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        // 5 failed login attempts -> temporary lock (423 Locked)
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(mapper.writeValueAsString(Map.of("email", "thuylinh.auth@example.com", "password", "BadPass" + i))))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", "thuylinh.auth@example.com", "password", "Yoga@2026"))))
                .andExpect(status().isLocked());

        // Forgot & Reset password (clears temp lockout and logs email)
        MvcResult forgotRes = mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", "thuylinh.auth@example.com"))))
                .andExpect(status().isOk())
                .andReturn();
        String resetToken = mapper.readTree(forgotRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("resetToken").asText();

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("token", resetToken, "newPassword", "Yoga@New2026"))))
                .andExpect(status().isOk());

        String newToken = TestHelper.loginAndGetToken(mockMvc, mapper, "thuylinh.auth@example.com", "Yoga@New2026");

        // Change password
        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + newToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("currentPassword", "Yoga@New2026", "newPassword", "Yoga@Final2026"))))
                .andExpect(status().isOk());
    }

    @Test
    void srs1327_adminUserManagement7RolesAndNotifications() throws Exception {
        String adminToken = TestHelper.loginAndGetToken(mockMvc, mapper, "admin@yogadaily.vn", "Yoga@123");
        String consultantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "consultant@yogadaily.vn", "Yoga@123");
        String studentToken = TestHelper.loginAndGetToken(mockMvc, mapper, "student@yogadaily.vn", "Yoga@123");

        // Admin sees all 7 SRS roles
        mockMvc.perform(get("/api/admin/users/roles").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(7));

        // Consultant can view student list (SRS 1.3.21), Student cannot (403)
        mockMvc.perform(get("/api/admin/users/students").header("Authorization", "Bearer " + consultantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", not(empty())));
        mockMvc.perform(get("/api/admin/users/students").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Admin creates internal user -> audit log recorded
        MvcResult created = mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", "Nhân viên Kế toán 2",
                                "email", "accountant2@yogadaily.vn",
                                "phone", "0901888999",
                                "password", "Yoga@123",
                                "role", "ACCOUNTANT"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ACCOUNTANT"))
                .andReturn();
        long newUserId = mapper.readTree(created.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // Admin locks user -> login rejected (403)
        mockMvc.perform(delete("/api/admin/users/" + newUserId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", "accountant2@yogadaily.vn", "password", "Yoga@123"))))
                .andExpect(status().isForbidden());

        // Audit logs recorded CREATE_USER & LOCK_USER
        mockMvc.perform(get("/api/admin/audit-logs?entityType=USER").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].action", hasItems("CREATE_USER", "LOCK_USER")));

        // Personal notifications & email logs
        mockMvc.perform(get("/api/notifications/my").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray());
        mockMvc.perform(get("/api/notifications/emails").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}

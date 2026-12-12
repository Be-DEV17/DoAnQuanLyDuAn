package com.yogastudio;

import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.security.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CoreHealthAndAuditIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuditLogService auditLogService;
    @Autowired private UserRepository userRepository;

    @Test
    void healthAndOpenApiDocsArePubliclyAccessible() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.database").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    void auditLogsRequireAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/audit-logs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "student@yogadaily.vn", roles = {"STUDENT"})
    void studentCannotViewAuditLogs() throws Exception {
        mockMvc.perform(get("/api/admin/audit-logs"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@yogadaily.vn", roles = {"ADMIN"})
    void adminCanViewRecordedAuditLogs() throws Exception {
        User admin = userRepository.findByEmailIgnoreCase("admin@yogadaily.vn").orElseThrow();
        AuthPrincipal actor = new AuthPrincipal(admin);
        auditLogService.record(actor, "CORE_INIT_TEST", "SYSTEM", "1", "Kiểm thử ghi nhật ký hệ thống");

        mockMvc.perform(get("/api/admin/audit-logs?entityType=SYSTEM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[*].action", hasItem("CORE_INIT_TEST")));
    }
}

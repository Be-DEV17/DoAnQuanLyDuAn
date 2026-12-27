package com.yogastudio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MemberImportAndMonitoringIntegrationTest {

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

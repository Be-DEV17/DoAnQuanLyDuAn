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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CmsAndBlogIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void srs21_26_27_publicWebsiteAndBlogHideDrafts() throws Exception {
        // 2.1 Trang chủ & Giới thiệu công khai
        mockMvc.perform(get("/api/site/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.heroAndHighlights", not(empty())))
                .andExpect(jsonPath("$.data.aboutSections", not(empty())))
                .andExpect(jsonPath("$.data.services", not(empty())))
                .andExpect(jsonPath("$.data.latestPosts", not(empty())));

        mockMvc.perform(get("/api/site/pages/about-brand"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        // Không lộ trang DRAFT -> 404
        mockMvc.perform(get("/api/site/pages/draft-secret-promo"))
                .andExpect(status().isNotFound());

        // Dịch vụ, Tuyển dụng & Thông tin liên hệ (1.3.5, 1.3.9, 2.7)
        mockMvc.perform(get("/api/site/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", not(empty())));

        mockMvc.perform(get("/api/site/recruitment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", not(empty())));

        mockMvc.perform(get("/api/site/contact-info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageKey").value("contact-info"));

        // 2.6 Blog & Video công khai — ẩn bài DRAFT
        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].slug", hasItem("5-tu-the-yoga-buoi-sang")))
                .andExpect(jsonPath("$.data[*].slug", hasItem("video-huong-dan-tho-bung")))
                .andExpect(jsonPath("$.data[*].slug", not(hasItem("bai-nhap-chua-xuat-ban"))));

        mockMvc.perform(get("/api/posts?category=VIDEO_PUBLIC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].slug", hasItem("video-huong-dan-tho-bung")));

        mockMvc.perform(get("/api/posts/bai-nhap-chua-xuat-ban"))
                .andExpect(status().isNotFound());
    }

    @Test
    void srs217_141_contentEditorGovernanceVersionConflictRoleSeparationAndAudit() throws Exception {
        String editorToken = TestHelper.loginAndGetToken(mockMvc, mapper, "editor@yogadaily.vn", "Yoga@123");
        String accountantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "accountant@yogadaily.vn", "Yoga@123");
        String studentToken = TestHelper.loginAndGetToken(mockMvc, mapper, "student@yogadaily.vn", "Yoga@123");
        String adminToken = TestHelper.loginAndGetToken(mockMvc, mapper, "admin@yogadaily.vn", "Yoga@123");

        // 1.4.1 Tách quyền: ACCOUNTANT & STUDENT không được quản lý CMS/Blog -> 403
        mockMvc.perform(get("/api/admin/posts").header("Authorization", "Bearer " + accountantToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/site-contents").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // 2.17 Content Editor tạo bài viết DRAFT -> chưa lộ ra public
        MvcResult created = mockMvc.perform(post("/api/admin/posts")
                        .header("Authorization", "Bearer " + editorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "slug", "yoga-thu-gian-buoi-toi",
                                "title", "Yoga Thư Giãn Buổi Tối",
                                "category", "BLOG_YOGA",
                                "content", "Nội dung hướng dẫn thư giãn...",
                                "status", "DRAFT"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn();
        JsonNode postNode = mapper.readTree(created.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        long postId = postNode.path("id").asLong();
        long v0 = postNode.path("version").asLong();

        mockMvc.perform(get("/api/posts/yoga-thu-gian-buoi-toi"))
                .andExpect(status().isNotFound());

        // Cập nhật hợp lệ với version hiện tại + xuất bản -> public xem được
        mockMvc.perform(put("/api/admin/posts/" + postId)
                        .header("Authorization", "Bearer " + editorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "slug", "yoga-thu-gian-buoi-toi",
                                "title", "Yoga Thư Giãn Buổi Tối (Bản Xuất Bản)",
                                "category", "BLOG_YOGA",
                                "content", "Nội dung hoàn thiện.",
                                "status", "PUBLISHED",
                                "version", v0
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        mockMvc.perform(get("/api/posts/yoga-thu-gian-buoi-toi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Yoga Thư Giãn Buổi Tối (Bản Xuất Bản)"));

        // Cập nhật với version cũ (mô phỏng xung đột đồng thời SRS 2.17) -> 409 Conflict
        mockMvc.perform(put("/api/admin/posts/" + postId)
                        .header("Authorization", "Bearer " + editorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "slug", "yoga-thu-gian-buoi-toi",
                                "title", "Bản ghi đè xung đột",
                                "category", "BLOG_YOGA",
                                "content", "Xung đột",
                                "status", "PUBLISHED",
                                "version", v0
                        ))))
                .andExpect(status().isConflict());

        // Ẩn bài viết -> public không còn xem được (404)
        mockMvc.perform(delete("/api/admin/posts/" + postId)
                        .header("Authorization", "Bearer " + editorToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/posts/yoga-thu-gian-buoi-toi"))
                .andExpect(status().isNotFound());

        // Kiểm tra Audit Log đã ghi nhận các thao tác CMS
        mockMvc.perform(get("/api/admin/audit-logs?entityType=BLOG_POST")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].action", hasItems("CREATE_BLOG_POST", "UPDATE_BLOG_POST", "HIDE_BLOG_POST")));
    }
}

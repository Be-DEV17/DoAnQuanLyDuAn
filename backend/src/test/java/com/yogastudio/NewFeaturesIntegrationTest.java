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

import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NewFeaturesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    private JsonNode parse(MvcResult res) throws Exception {
        return mapper.readTree(res.getResponse().getContentAsString());
    }

    private String registerAndGetToken(String fullName, String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", fullName,
                                "email", email,
                                "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return parse(res).path("data").path("accessToken").asText();
    }

    @Test
    void feature1_cancelOrderAutomaticallyCancelsPendingPayments() throws Exception {
        String token = registerAndGetToken("Học Viên Hủy Đơn", "cancelpay.test@yogadaily.vn", "Yoga@123");

        MvcResult ordRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":2}"))
                .andExpect(status().isOk())
                .andReturn();
        String orderCode = parse(ordRes).path("data").path("orderCode").asText();

        mockMvc.perform(post("/api/payments/orders/" + orderCode + "/pay")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"ONLINE_GATEWAY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.payment.status").value("PENDING"));

        mockMvc.perform(patch("/api/orders/" + orderCode + "/cancel")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        mockMvc.perform(get("/api/payments/my")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].orderCode").value(orderCode))
                .andExpect(jsonPath("$.data[0].status").value("CANCELLED"));
    }

    @Test
    void feature2_realCourseReviewsRequirePurchaseAndLessonParticipation() throws Exception {
        String token = registerAndGetToken("Học Viên Đánh Giá Thật", "realreview.test@yogadaily.vn", "Yoga@123");

        // Before purchase -> 403
        mockMvc.perform(post("/api/courses/1/reviews")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Thử đánh giá khi chưa mua\"}"))
                .andExpect(status().isForbidden());

        // Buy & pay course 1
        MvcResult ordRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":1}"))
                .andExpect(status().isOk()).andReturn();
        String orderCode = parse(ordRes).path("data").path("orderCode").asText();

        MvcResult payRes = mockMvc.perform(post("/api/payments/orders/" + orderCode + "/pay")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"ONLINE_GATEWAY\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode cb = parse(payRes).path("data").path("callbackSamplePayload");
        mockMvc.perform(post("/api/payments/gateway/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(cb)))
                .andExpect(status().isOk());

        // Bought but NOT yet participated in any lesson -> still 403!
        mockMvc.perform(post("/api/courses/1/reviews")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Mua xong chưa học\"}"))
                .andExpect(status().isForbidden());

        // Participate in 1 lesson -> now eligible & can submit real review!
        MvcResult curRes = mockMvc.perform(get("/api/courses/1/curriculum")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        long firstLessonId = parse(curRes).path("data").path("modules").get(0).path("lessons").get(0).path("id").asLong();

        mockMvc.perform(post("/api/lessons/" + firstLessonId + "/progress")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"watchedSeconds\":60,\"completed\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/courses/1/reviews")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Giáo trình rất rõ ràng và dễ tập theo!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rating").value(5));

        mockMvc.perform(get("/api/courses/1/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalReviews", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.averageRating").value(5.0));
    }

    @Test
    void feature4_mediaUploadAndBlogVideoAccessForInstructorAndAdmin() throws Exception {
        String instructorToken = TestHelper.loginAndGetToken(mockMvc, mapper, "instructor@yogadaily.vn", "Yoga@123");
        String studentToken = TestHelper.loginAndGetToken(mockMvc, mapper, "student@yogadaily.vn", "Yoga@123");

        MockMultipartFile videoFile = new MockMultipartFile(
                "file", "yoga-demo.mp4", "video/mp4", "fake-mp4-binary-content".getBytes());

        mockMvc.perform(multipart("/api/media/upload")
                        .file(videoFile)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        MvcResult upRes = mockMvc.perform(multipart("/api/media/upload")
                        .file(videoFile)
                        .header("Authorization", "Bearer " + instructorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mediaType").value("VIDEO"))
                .andExpect(jsonPath("$.data.url", startsWith("/uploads/videos/")))
                .andReturn();
        String uploadedUrl = parse(upRes).path("data").path("url").asText();

        mockMvc.perform(post("/api/admin/posts")
                        .header("Authorization", "Bearer " + instructorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"hlv-video-test-" + System.currentTimeMillis()
                                + "\",\"title\":\"Video HLV Test\",\"category\":\"VIDEO_PUBLIC\",\"status\":\"PUBLISHED\",\"videoUrl\":\""
                                + uploadedUrl + "\",\"content\":\"Nội dung hướng dẫn\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.videoUrl").value(uploadedUrl));
    }

    @Test
    void feature5_sevenRuleCancellationAndProratedRefundWorkflow() throws Exception {
        String studentToken = registerAndGetToken("Hội Viên Hủy Gói", "cancelpkg.test@yogadaily.vn", "Yoga@123");
        String accountantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "accountant@yogadaily.vn", "Yoga@123");

        MvcResult ordRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":1}"))
                .andExpect(status().isOk()).andReturn();
        String orderCode = parse(ordRes).path("data").path("orderCode").asText();

        MvcResult payRes = mockMvc.perform(post("/api/payments/orders/" + orderCode + "/pay")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"ONLINE_GATEWAY\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode cb = parse(payRes).path("data").path("callbackSamplePayload");
        mockMvc.perform(post("/api/payments/gateway/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(cb)))
                .andExpect(status().isOk());

        MvcResult enrRes = mockMvc.perform(get("/api/enrollments/my")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        long enrollmentId = parse(enrRes).path("data").get(0).path("id").asLong();

        // Rule 4: 0 sessions used -> 100% refund
        mockMvc.perform(get("/api/enrollments/" + enrollmentId + "/cancel-preview")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.usedSessions").value(0))
                .andExpect(jsonPath("$.data.deductedAmount").value(0))
                .andExpect(jsonPath("$.data.refundAmount").value(690000));

        // Rule 2 & 3: Participate in 1 lesson -> prorated deduction & refund
        MvcResult curRes = mockMvc.perform(get("/api/courses/1/curriculum")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        long lesson1 = parse(curRes).path("data").path("modules").get(0).path("lessons").get(0).path("id").asLong();
        mockMvc.perform(post("/api/lessons/" + lesson1 + "/progress")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"watchedSeconds\":120,\"completed\":true}"))
                .andExpect(status().isOk());

        MvcResult previewPartial = mockMvc.perform(get("/api/enrollments/" + enrollmentId + "/cancel-preview")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.usedSessions").value(1))
                .andReturn();
        JsonNode pData = parse(previewPartial).path("data");
        assertTrue(pData.path("deductedAmount").asDouble() > 0);
        assertEquals(pData.path("paidAmount").asDouble(),
                pData.path("deductedAmount").asDouble() + pData.path("refundAmount").asDouble(), 1.0);

        // Rule 1 & 7: Submit cancellation request -> PENDING_APPROVAL, package still ACTIVE!
        MvcResult reqRes = mockMvc.perform(post("/api/enrollments/" + enrollmentId + "/cancel-request")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Bận công tác đột xuất\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.requestStatus").value("PENDING_APPROVAL"))
                .andReturn();
        long cancelReqId = parse(reqRes).path("data").path("id").asLong();

        mockMvc.perform(get("/api/courses/1/curriculum")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());

        // Rule 5 & 6: Accountant approves -> enrollment becomes CANCELLED, blocked 403, history saved!
        mockMvc.perform(patch("/api/admin/cancellation-requests/" + cancelReqId + "/approve")
                        .header("Authorization", "Bearer " + accountantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewNote\":\"Đã duyệt hoàn phần còn lại\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.requestStatus").value("APPROVED"))
                .andExpect(jsonPath("$.data.refundStatus").value("REFUNDED"));

        mockMvc.perform(get("/api/courses/1/curriculum")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/cancellation-requests/my")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].requestStatus").value("APPROVED"))
                .andExpect(jsonPath("$.data[0].usedSessions").value(1));
    }

    @Test
    void feature6_realClassRegistrationUpdatesRealEnrolledCount() throws Exception {
        String courseMgrToken = TestHelper.loginAndGetToken(mockMvc, mapper, "coursemanager@yogadaily.vn", "Yoga@123");
        String studentToken = registerAndGetToken("Học Viên Đăng Ký Lớp", "classreg.test@yogadaily.vn", "Yoga@123");

        // Create fresh schedule starting at 0 enrolled
        MvcResult sRes = mockMvc.perform(post("/api/admin/schedules")
                        .header("Authorization", "Bearer " + courseMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":1,\"scheduleDate\":\"" + java.time.LocalDate.now().plusDays(10)
                                + "\",\"startTime\":\"09:00:00\",\"endTime\":\"10:00:00\",\"location\":\"Phòng Thật\",\"capacity\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enrolledCount").value(0))
                .andReturn();
        long schedId = parse(sRes).path("data").path("id").asLong();

        // Register -> real count becomes 1/10 & creates payment record
        mockMvc.perform(post("/api/schedules/" + schedId + "/register")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"ONLINE_GATEWAY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enrolledCount").value(1))
                .andExpect(jsonPath("$.data.availableSlots").value(9))
                .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"));

        // Pay online for the class package -> PAID
        mockMvc.perform(post("/api/schedules/" + schedId + "/pay")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"ONLINE_GATEWAY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));

        // Duplicate registration -> 409
        mockMvc.perform(post("/api/schedules/" + schedId + "/register")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isConflict());

        // Cancel registration -> real count returns to 0/10
        mockMvc.perform(delete("/api/schedules/" + schedId + "/register")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enrolledCount").value(0))
                .andExpect(jsonPath("$.data.availableSlots").value(10));
    }
}

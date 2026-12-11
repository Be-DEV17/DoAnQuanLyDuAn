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
class OrderPaymentAndReportIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void srs211_212_213_218_ordersOnlineGatewayManualVerificationRefundAndSeparatedReport() throws Exception {
        MvcResult coursesRes = mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode courses = mapper.readTree(coursesRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        long slimId = 0, oldId = 0, contactId = 0, basicId = 0;
        for (JsonNode c : courses) {
            switch (c.path("code").asText()) {
                case "ONL-BASIC-01" -> basicId = c.path("id").asLong();
                case "ONL-SLIM-01" -> slimId = c.path("id").asLong();
                case "ONL-OLD-01" -> oldId = c.path("id").asLong();
                case "ONL-TTC-01" -> contactId = c.path("id").asLong();
            }
        }

        String student1Token = TestHelper.loginAndGetToken(mockMvc, mapper, "student@yogadaily.vn", "Yoga@123");
        String student2Token = TestHelper.loginAndGetToken(mockMvc, mapper, "student2@yogadaily.vn", "Yoga@123");
        String accountantToken = TestHelper.loginAndGetToken(mockMvc, mapper, "accountant@yogadaily.vn", "Yoga@123");
        String editorToken = TestHelper.loginAndGetToken(mockMvc, mapper, "editor@yogadaily.vn", "Yoga@123");
        String courseMgrToken = TestHelper.loginAndGetToken(mockMvc, mapper, "coursemanager@yogadaily.vn", "Yoga@123");
        String adminToken = TestHelper.loginAndGetToken(mockMvc, mapper, "admin@yogadaily.vn", "Yoga@123");

        // 1.4.1 Tách quyền: CONTENT_EDITOR & COURSE_MANAGER không được duyệt thanh toán -> 403
        mockMvc.perform(get("/api/admin/payments/pending").header("Authorization", "Bearer " + editorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/payments/pending").header("Authorization", "Bearer " + courseMgrToken))
                .andExpect(status().isForbidden());

        // 2.11 Chặn mua khóa ngừng bán & khóa chưa có giá; cảnh báo giá đổi (409)
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("courseId", oldId))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("courseId", contactId))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("courseId", slimId, "expectedPrice", 100000))))
                .andExpect(status().isConflict());

        // 2.11 Tạo đơn mua khóa SLIM có áp voucher YOGA20 (snapshot giá)
        MvcResult orderRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("courseId", slimId, "promotionCode", "YOGA20"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.discountAmount").value(238000))
                .andReturn();
        JsonNode orderNode = mapper.readTree(orderRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        String orderCode = orderNode.path("orderCode").asText();
        long orderId = orderNode.path("id").asLong();

        // 1.4.1 student2 không được xem đơn của student1 -> 403
        mockMvc.perform(get("/api/orders/" + orderCode).header("Authorization", "Bearer " + student2Token))
                .andExpect(status().isForbidden());

        // 2.12 Thanh toán Online Gateway + HMAC callback + Idempotency
        MvcResult payRes = mockMvc.perform(post("/api/payments/orders/" + orderCode + "/pay")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("method", "ONLINE_GATEWAY"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cb = mapper.readTree(payRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("callbackSamplePayload");

        mockMvc.perform(post("/api/payments/gateway/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "transactionRef", cb.path("transactionRef").asText(),
                                "status", "SUCCESS",
                                "signature", "invalid-sig"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/payments/gateway/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(cb)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enrollmentGranted").value(true));

        // Callback lặp -> idempotent, không cấp quyền trùng
        mockMvc.perform(post("/api/payments/gateway/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(cb)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.idempotent").value(true));

        // 2.12 & 2.13 Luồng chuyển khoản thủ công: nộp chứng từ KHÔNG tự cấp quyền -> Kế toán duyệt -> chặn duyệt lặp 409
        MvcResult bankOrderRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("courseId", basicId))))
                .andExpect(status().isOk())
                .andReturn();
        String bankOrderCode = mapper.readTree(bankOrderRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("orderCode").asText();

        MvcResult bankPayRes = mockMvc.perform(post("/api/payments/orders/" + bankOrderCode + "/pay")
                        .header("Authorization", "Bearer " + student2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("method", "BANK_TRANSFER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.transferInstructions.transferContent").value(bankOrderCode))
                .andReturn();
        long bankPaymentId = mapper.readTree(bankPayRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("payment").path("id").asLong();

        mockMvc.perform(post("/api/payments/" + bankPaymentId + "/submit-proof")
                        .header("Authorization", "Bearer " + student2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("proofNote", "Đã CK VCB 690000", "proofUrl", "https://cdn.yogadaily.vn/proofs/r1.png"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_VERIFICATION"));

        // Kế toán duyệt thủ công -> PAID + lưu verifiedBy & cấp quyền học
        mockMvc.perform(patch("/api/admin/payments/" + bankPaymentId + "/approve")
                        .header("Authorization", "Bearer " + accountantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("verificationNote", "Khớp sao kê VCB"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.verifiedBy", notNullValue()));

        // Chặn xác nhận lặp -> 409 Conflict
        mockMvc.perform(patch("/api/admin/payments/" + bankPaymentId + "/approve")
                        .header("Authorization", "Bearer " + accountantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("verificationNote", "Duyệt lại"))))
                .andExpect(status().isConflict());

        // 2.18 Hoàn tiền đơn hàng & Báo cáo tách riêng Doanh thu đã xác nhận vs Đơn hủy/Hoàn tiền
        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/refund?reason=Hoan+tien+theo+chinh+sach")
                        .header("Authorization", "Bearer " + accountantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REFUNDED"));

        mockMvc.perform(get("/api/admin/reports/summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.financialSummary.confirmedRevenue", greaterThan(0.0)))
                .andExpect(jsonPath("$.data.financialSummary.refundedOrdersAmount", greaterThan(0.0)))
                .andExpect(jsonPath("$.data.financialSummary.cancelledOrdersAmount", greaterThan(0.0)));
    }
}

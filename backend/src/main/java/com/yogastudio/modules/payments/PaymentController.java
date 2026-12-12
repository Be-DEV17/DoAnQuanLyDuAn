package com.yogastudio.modules.payments;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "06. Thanh toán Khóa học Online & Chứng từ Chuyển khoản (SRS 2.12)")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    public record InitiatePaymentRequest(String method) {}
    public record GatewayCallbackRequest(String transactionRef, String status, String signature) {}
    public record SubmitProofRequest(String proofNote, String proofUrl) {}

    @PostMapping("/orders/{orderCode}/pay")
    @Operation(summary = "Chọn phương thức thanh toán cho đơn hàng (ONLINE_GATEWAY | BANK_TRANSFER | CASH) (SRS 2.12)")
    public ApiResponse<Map<String, Object>> initiatePayment(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable String orderCode,
            @RequestBody(required = false) InitiatePaymentRequest req) {
        String method = req != null ? req.method() : "ONLINE_GATEWAY";
        return ApiResponse.ok(paymentService.initiatePayment(user.getId(), orderCode, method),
                "Khởi tạo thanh toán thành công");
    }

    @PostMapping("/gateway/callback")
    @Operation(summary = "Webhook callback từ cổng thanh toán trực tuyến (kiểm tra HMAC & chống cấp quyền trùng) (SRS 2.12)")
    public ApiResponse<Map<String, Object>> gatewayCallback(@RequestBody GatewayCallbackRequest req) {
        return ApiResponse.ok(paymentService.handleGatewayCallback(req.transactionRef(), req.status(), req.signature()),
                "Đã xử lý kết quả thanh toán");
    }

    @GetMapping("/gateway/return")
    @Operation(summary = "Return URL sau khi học viên hoàn tất thanh toán trên cổng trực tuyến (SRS 2.12)")
    public ApiResponse<Map<String, Object>> gatewayReturn(
            @RequestParam String transactionRef,
            @RequestParam(defaultValue = "SUCCESS") String status,
            @RequestParam String signature) {
        return ApiResponse.ok(paymentService.handleGatewayCallback(transactionRef, status, signature),
                "Đã nhận kết quả trả về từ cổng thanh toán");
    }

    @PostMapping("/{paymentId}/submit-proof")
    @Operation(summary = "Học viên gửi chứng từ chuyển khoản để Kế toán đối soát (không tự cấp quyền) (SRS 2.12)")
    public ApiResponse<PaymentService.PaymentDto> submitProof(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable Long paymentId,
            @RequestBody SubmitProofRequest req) {
        return ApiResponse.ok(paymentService.submitTransferProof(user.getId(), paymentId, req.proofNote(), req.proofUrl()),
                "Đã gửi chứng từ chuyển khoản. Giao dịch đang chờ Kế toán xác nhận.");
    }

    @GetMapping("/my")
    @Operation(summary = "Lịch sử giao dịch thanh toán của tài khoản hiện tại")
    public ApiResponse<List<PaymentService.PaymentDto>> myPayments(@AuthenticationPrincipal AuthPrincipal user) {
        return ApiResponse.ok(paymentService.listMyPayments(user.getId()));
    }
}

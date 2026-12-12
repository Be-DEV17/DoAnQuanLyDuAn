package com.yogastudio.modules.payments;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/payments")
@PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN')")
@Tag(name = "07. Xác nhận Thanh toán Thủ công & Đối soát Kế toán (SRS 2.13, 1.4.1)")
public class AdminPaymentController {

    private final PaymentService paymentService;

    public AdminPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    public record VerifyPaymentRequest(String verificationNote, Boolean requestMoreInfo) {}

    @GetMapping("/pending")
    @Operation(summary = "Danh sách giao dịch chờ xác nhận thủ công (tìm theo mã đơn, học viên, số tiền, ngày) (SRS 2.13)")
    public ApiResponse<List<PaymentService.PaymentDto>> listPending(
            @RequestParam(required = false) String orderCode,
            @RequestParam(required = false) String studentKeyword,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ApiResponse.ok(paymentService.searchPayments(
                "PENDING_VERIFICATION", orderCode, studentKeyword, minAmount, maxAmount, fromDate, toDate));
    }

    @GetMapping
    @Operation(summary = "Tra cứu toàn bộ giao dịch thanh toán theo bộ lọc (SRS 2.13, 2.18)")
    public ApiResponse<List<PaymentService.PaymentDto>> searchAll(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderCode,
            @RequestParam(required = false) String studentKeyword,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ApiResponse.ok(paymentService.searchPayments(
                status, orderCode, studentKeyword, minAmount, maxAmount, fromDate, toDate));
    }

    @PatchMapping("/{id}/approve")
    @Operation(summary = "Accountant / Admin xác nhận thanh toán thủ công & kích hoạt quyền học (chống duyệt lặp) (SRS 2.13)")
    public ApiResponse<PaymentService.PaymentDto> approve(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @RequestBody(required = false) VerifyPaymentRequest req) {
        String note = req != null ? req.verificationNote() : null;
        return ApiResponse.ok(paymentService.approveManualPayment(actor, id, note),
                "Đã xác nhận thanh toán và kích hoạt quyền học cho học viên");
    }

    @PatchMapping("/{id}/reject")
    @Operation(summary = "Accountant / Admin từ chối giao dịch hoặc yêu cầu bổ sung chứng từ (SRS 2.13)")
    public ApiResponse<PaymentService.PaymentDto> reject(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @RequestBody VerifyPaymentRequest req) {
        boolean moreInfo = req != null && Boolean.TRUE.equals(req.requestMoreInfo());
        String note = req != null ? req.verificationNote() : null;
        return ApiResponse.ok(paymentService.rejectManualPayment(actor, id, note, moreInfo),
                moreInfo ? "Đã chuyển trạng thái chờ bổ sung chứng từ" : "Đã từ chối giao dịch thanh toán");
    }
}

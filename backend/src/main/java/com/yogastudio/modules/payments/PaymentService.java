package com.yogastudio.modules.payments;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.config.AppProperties;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.lms.CourseOrder;
import com.yogastudio.modules.lms.CourseOrderRepository;
import com.yogastudio.modules.lms.EnrollmentService;
import com.yogastudio.modules.notifications.NotificationService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final CourseOrderRepository orderRepository;
    private final UserRepository userRepository;
    private final EnrollmentService enrollmentService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final AppProperties appProperties;

    public PaymentService(PaymentRepository paymentRepository,
                          CourseOrderRepository orderRepository,
                          UserRepository userRepository,
                          EnrollmentService enrollmentService,
                          NotificationService notificationService,
                          AuditLogService auditLogService,
                          AppProperties appProperties) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.enrollmentService = enrollmentService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.appProperties = appProperties;
    }

    public record PaymentDto(
            Long id, Long orderId, String orderCode, Long userId, String studentName, String studentEmail,
            String courseTitle, BigDecimal amount, String method, String status, String transactionRef,
            String transferContent, String proofNote, String proofUrl, boolean duplicateFlagged,
            Long verifiedBy, LocalDateTime verifiedAt, String verificationNote,
            LocalDateTime paidAt, LocalDateTime createdAt
    ) {
        public static PaymentDto from(Payment p) {
            return new PaymentDto(
                    p.getId(), p.getOrder().getId(), p.getOrder().getOrderCode(),
                    p.getUser().getId(), p.getUser().getFullName(), p.getUser().getEmail(),
                    p.getOrder().getCourseTitleSnapshot(), p.getAmount(), p.getMethod(), p.getStatus(),
                    p.getTransactionRef(), p.getTransferContent(), p.getProofNote(), p.getProofUrl(),
                    Boolean.TRUE.equals(p.getDuplicateFlagged()),
                    p.getVerifiedBy(), p.getVerifiedAt(), p.getVerificationNote(),
                    p.getPaidAt(), p.getCreatedAt()
            );
        }
    }

    /**
     * SRS 2.12: Chọn phương thức thanh toán cho đơn hàng (ONLINE_GATEWAY | BANK_TRANSFER | CASH).
     */
    @Transactional
    public Map<String, Object> initiatePayment(Long userId, String orderCode, String rawMethod) {
        CourseOrder order = orderRepository.findByOrderCodeIgnoreCase(orderCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (!Objects.equals(order.getUser().getId(), userId)) {
            throw new BusinessException("Bạn không có quyền thanh toán đơn hàng của tài khoản khác", HttpStatus.FORBIDDEN);
        }
        if (List.of("PAID", "COMPLETED").contains(order.getStatus().toUpperCase())) {
            throw new BusinessException("Đơn hàng này đã được thanh toán", HttpStatus.CONFLICT);
        }
        if (List.of("CANCELLED", "REFUNDED").contains(order.getStatus().toUpperCase())) {
            throw new BusinessException("Đơn hàng đã bị hủy hoặc hoàn tiền, không thể thanh toán");
        }

        String method = (rawMethod == null || rawMethod.isBlank()) ? "ONLINE_GATEWAY" : rawMethod.trim().toUpperCase();
        if (!List.of("ONLINE_GATEWAY", "BANK_TRANSFER", "CASH").contains(method)) {
            throw new BusinessException("Phương thức thanh toán không hợp lệ (ONLINE_GATEWAY / BANK_TRANSFER / CASH)");
        }

        String txRef = "TX-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setUser(order.getUser());
        payment.setAmount(order.getFinalAmount());
        payment.setMethod(method);
        payment.setTransactionRef(txRef);
        payment.setTransferContent(order.getOrderCode());

        Map<String, Object> res = new LinkedHashMap<>();
        if ("ONLINE_GATEWAY".equals(method)) {
            payment.setStatus("PENDING");
            order.setPaymentMethod("ONLINE_GATEWAY");
            order.setStatus("PENDING");
            payment = paymentRepository.save(payment);
            orderRepository.save(order);

            String sig = computeHmac(txRef + "|" + payment.getAmount().toPlainString() + "|SUCCESS");
            res.put("payment", PaymentDto.from(payment));
            res.put("gatewayUrl", appProperties.getPayment().getBaseUrl()
                    + "/api/payments/gateway/return?transactionRef=" + txRef + "&status=SUCCESS&signature=" + sig);
            res.put("callbackSamplePayload", Map.of(
                    "transactionRef", txRef,
                    "status", "SUCCESS",
                    "signature", sig
            ));
        } else {
            // BANK_TRANSFER hoặc CASH -> chờ kế toán xác nhận thủ công (SRS 2.12 & 2.13)
            payment.setStatus("PENDING_VERIFICATION");
            order.setPaymentMethod(method);
            order.setStatus("AWAITING_VERIFICATION");
            payment = paymentRepository.save(payment);
            orderRepository.save(order);

            res.put("payment", PaymentDto.from(payment));
            if ("BANK_TRANSFER".equals(method)) {
                res.put("transferInstructions", Map.of(
                        "bankName", appProperties.getPayment().getBankName(),
                        "accountNumber", appProperties.getPayment().getBankAccountNo(),
                        "accountHolder", appProperties.getPayment().getBankAccountHolder(),
                        "amount", payment.getAmount(),
                        "transferContent", payment.getTransferContent(),
                        "note", "Sau khi chuyển khoản, bạn có thể gửi thông tin chứng từ; quyền học sẽ được cấp sau khi Kế toán đối soát thành công."
                ));
            } else {
                res.put("cashInstructions", "Vui lòng thanh toán tiền mặt tại quầy lễ tân với mã đơn " + order.getOrderCode());
            }
        }
        return res;
    }

    /**
     * SRS 2.12: Callback từ cổng thanh toán trực tuyến (kiểm tra chữ ký HMAC + chống cấp quyền trùng + cảnh báo thanh toán trùng).
     */
    @Transactional
    public Map<String, Object> handleGatewayCallback(String transactionRef, String status, String signature) {
        Payment payment = paymentRepository.findByTransactionRef(transactionRef.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch: " + transactionRef));

        String normalizedStatus = status != null ? status.trim().toUpperCase() : "FAILED";
        String expectedSig = computeHmac(payment.getTransactionRef() + "|" + payment.getAmount().toPlainString() + "|" + normalizedStatus);
        if (signature == null || !expectedSig.equalsIgnoreCase(signature.trim())) {
            throw new BusinessException("Chữ ký xác thực cổng thanh toán không hợp lệ", HttpStatus.UNAUTHORIZED);
        }

        // Idempotency & Duplicate payment detection (SRS 2.12 Exception Flow)
        if ("PAID".equalsIgnoreCase(payment.getStatus())) {
            payment.setDuplicateFlagged(true);
            paymentRepository.save(payment);
            notifyAccountants("Cảnh báo callback thanh toán trùng",
                    "Giao dịch " + payment.getTransactionRef() + " của đơn " + payment.getOrder().getOrderCode() + " nhận callback lặp.");
            return Map.of("payment", PaymentDto.from(payment), "idempotent", true, "message", "Giao dịch đã được xử lý trước đó");
        }

        CourseOrder order = payment.getOrder();
        if ("SUCCESS".equals(normalizedStatus) || "PAID".equals(normalizedStatus)) {
            if ("COMPLETED".equalsIgnoreCase(order.getStatus()) || "PAID".equalsIgnoreCase(order.getStatus())) {
                // Đơn đã thanh toán qua giao dịch khác -> ghi nhận giao dịch, cảnh báo kế toán, KHÔNG cấp quyền trùng
                payment.setStatus("PAID");
                payment.setPaidAt(LocalDateTime.now());
                payment.setDuplicateFlagged(true);
                paymentRepository.save(payment);
                notifyAccountants("Cảnh báo thanh toán trùng đơn hàng",
                        "Đơn " + order.getOrderCode() + " đã có thanh toán thành công trước đó. Giao dịch lặp: " + payment.getTransactionRef());
                return Map.of("payment", PaymentDto.from(payment), "duplicateWarning", true);
            }

            payment.setStatus("PAID");
            payment.setPaidAt(LocalDateTime.now());
            paymentRepository.save(payment);

            order.setStatus("COMPLETED");
            orderRepository.save(order);

            enrollmentService.grantAccess(order.getUser(), order.getCourse(), order.getId(), null, "ONLINE_PAYMENT", null);
            return Map.of("payment", PaymentDto.from(payment), "orderStatus", order.getStatus(), "enrollmentGranted", true);
        }

        payment.setStatus("FAILED");
        paymentRepository.save(payment);
        order.setStatus("FAILED");
        orderRepository.save(order);
        return Map.of("payment", PaymentDto.from(payment), "orderStatus", order.getStatus(), "enrollmentGranted", false);
    }

    /**
     * SRS 2.12 Business Rule: Học viên gửi thông tin/ảnh chứng từ chuyển khoản để Kế toán đối soát.
     * TUYỆT ĐỐI KHÔNG tự động cấp quyền học chỉ từ ảnh chụp màn hình!
     */
    @Transactional
    public PaymentDto submitTransferProof(Long userId, Long paymentId, String proofNote, String proofUrl) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch thanh toán"));
        if (!Objects.equals(payment.getUser().getId(), userId)) {
            throw new BusinessException("Bạn không có quyền cập nhật giao dịch của tài khoản khác", HttpStatus.FORBIDDEN);
        }
        if ("PAID".equalsIgnoreCase(payment.getStatus())) {
            throw new BusinessException("Giao dịch này đã được xác nhận thanh toán");
        }
        payment.setProofNote(proofNote);
        payment.setProofUrl(proofUrl);
        payment.setStatus("PENDING_VERIFICATION");
        payment.getOrder().setStatus("AWAITING_VERIFICATION");
        orderRepository.save(payment.getOrder());
        payment = paymentRepository.save(payment);

        notifyAccountants("Học viên gửi chứng từ chuyển khoản",
                "Đơn " + payment.getOrder().getOrderCode() + " (" + payment.getAmount() + " VND) chờ kế toán đối soát.");
        return PaymentDto.from(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> listMyPayments(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(PaymentDto::from).toList();
    }

    // ===== SRS 2.13: Xác nhận thanh toán thủ công (ACCOUNTANT / ADMIN) =====

    @Transactional(readOnly = true)
    public List<PaymentDto> searchPayments(String status, String orderCode, String studentKeyword,
                                           BigDecimal minAmount, BigDecimal maxAmount,
                                           LocalDate fromDate, LocalDate toDate) {
        return paymentRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(p -> status == null || status.isBlank() || p.getStatus().equalsIgnoreCase(status.trim()))
                .filter(p -> orderCode == null || orderCode.isBlank()
                        || p.getOrder().getOrderCode().toLowerCase().contains(orderCode.trim().toLowerCase()))
                .filter(p -> studentKeyword == null || studentKeyword.isBlank()
                        || p.getUser().getFullName().toLowerCase().contains(studentKeyword.trim().toLowerCase())
                        || p.getUser().getEmail().toLowerCase().contains(studentKeyword.trim().toLowerCase()))
                .filter(p -> minAmount == null || p.getAmount().compareTo(minAmount) >= 0)
                .filter(p -> maxAmount == null || p.getAmount().compareTo(maxAmount) <= 0)
                .filter(p -> fromDate == null || !p.getCreatedAt().toLocalDate().isBefore(fromDate))
                .filter(p -> toDate == null || !p.getCreatedAt().toLocalDate().isAfter(toDate))
                .map(PaymentDto::from)
                .toList();
    }

    /**
     * SRS 2.13: Kế toán xác nhận giao dịch thủ công -> lưu người duyệt, thời điểm, ghi chú, chống xác nhận lặp & tự động kích hoạt quyền học.
     */
    @Transactional
    public PaymentDto approveManualPayment(AuthPrincipal actor, Long paymentId, String verificationNote) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
        if ("PAID".equalsIgnoreCase(payment.getStatus())) {
            throw new BusinessException("Giao dịch này đã được xác nhận trước đó bởi nhân sự #" + payment.getVerifiedBy()
                    + " lúc " + payment.getVerifiedAt() + ". Không thể xác nhận lặp.", HttpStatus.CONFLICT);
        }
        if ("REFUNDED".equalsIgnoreCase(payment.getStatus())) {
            throw new BusinessException("Giao dịch đã hoàn tiền, không thể xác nhận thanh toán");
        }

        payment.setStatus("PAID");
        payment.setPaidAt(LocalDateTime.now());
        payment.setVerifiedBy(actor.getId());
        payment.setVerifiedAt(LocalDateTime.now());
        payment.setVerificationNote(verificationNote != null && !verificationNote.isBlank()
                ? verificationNote.trim() : "Đã đối soát giao dịch hợp lệ");
        payment = paymentRepository.save(payment);

        CourseOrder order = payment.getOrder();
        order.setStatus("COMPLETED");
        orderRepository.save(order);

        enrollmentService.grantAccess(order.getUser(), order.getCourse(), order.getId(), null, "MANUAL_APPROVAL", actor);
        auditLogService.record(actor, "APPROVE_PAYMENT", "PAYMENT", payment.getId(),
                "Xác nhận thanh toán thủ công đơn " + order.getOrderCode() + " số tiền " + payment.getAmount()
                        + " — " + payment.getVerificationNote());

        return PaymentDto.from(payment);
    }

    /**
     * SRS 2.13: Kế toán từ chối hoặc yêu cầu bổ sung chứng từ (giữ/đổi trạng thái, ghi nhật ký).
     */
    @Transactional
    public PaymentDto rejectManualPayment(AuthPrincipal actor, Long paymentId, String verificationNote, boolean requestMoreInfo) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
        if ("PAID".equalsIgnoreCase(payment.getStatus())) {
            throw new BusinessException("Giao dịch đã được xác nhận thanh toán, không thể từ chối (vui lòng dùng quy trình hoàn tiền)", HttpStatus.CONFLICT);
        }
        if (verificationNote == null || verificationNote.isBlank()) {
            throw new BusinessException("Vui lòng nhập lý do từ chối hoặc yêu cầu bổ sung chứng từ");
        }

        payment.setStatus(requestMoreInfo ? "PENDING_VERIFICATION" : "REJECTED");
        payment.setVerifiedBy(actor.getId());
        payment.setVerifiedAt(LocalDateTime.now());
        payment.setVerificationNote(verificationNote.trim());
        payment = paymentRepository.save(payment);

        CourseOrder order = payment.getOrder();
        order.setStatus(requestMoreInfo ? "AWAITING_VERIFICATION" : "FAILED");
        order.setNote(verificationNote.trim());
        orderRepository.save(order);

        notificationService.notify(order.getUser().getId(), "PAYMENT_UPDATE",
                requestMoreInfo ? "Yêu cầu bổ sung chứng từ thanh toán" : "Giao dịch thanh toán chưa được xác nhận",
                "Đơn hàng " + order.getOrderCode() + ": " + verificationNote.trim());
        auditLogService.record(actor, requestMoreInfo ? "REQUEST_PAYMENT_INFO" : "REJECT_PAYMENT",
                "PAYMENT", payment.getId(),
                "Đơn " + order.getOrderCode() + " -> " + payment.getStatus() + ": " + verificationNote.trim());

        return PaymentDto.from(payment);
    }

    public String computeHmac(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(appProperties.getPayment().getGatewaySecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] bytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception ex) {
            throw new BusinessException("Lỗi ký chữ ký thanh toán", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void notifyAccountants(String title, String message) {
        List<User> accountants = userRepository.findByRoleCode("ACCOUNTANT");
        for (User a : accountants) {
            notificationService.notify(a.getId(), "PAYMENT_ALERT", title, message);
        }
    }
}

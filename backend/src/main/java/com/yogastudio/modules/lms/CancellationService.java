package com.yogastudio.modules.lms;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.notifications.NotificationService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class CancellationService {

    private final CancellationRequestRepository cancellationRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseOrderRepository orderRepository;
    private final CourseLessonRepository lessonRepository;
    private final LessonProgressRepository progressRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public CancellationService(CancellationRequestRepository cancellationRepository,
                               CourseEnrollmentRepository enrollmentRepository,
                               CourseOrderRepository orderRepository,
                               CourseLessonRepository lessonRepository,
                               LessonProgressRepository progressRepository,
                               UserRepository userRepository,
                               NotificationService notificationService,
                               AuditLogService auditLogService) {
        this.cancellationRepository = cancellationRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.orderRepository = orderRepository;
        this.lessonRepository = lessonRepository;
        this.progressRepository = progressRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    public record RefundCalculation(
            Long enrollmentId, Long courseId, String courseTitle,
            int totalSessions, int usedSessions,
            BigDecimal paidAmount, BigDecimal unitPrice,
            BigDecimal deductedAmount, BigDecimal refundAmount,
            String policyExplanation
    ) {}

    public record CancellationRequestDto(
            Long id, Long enrollmentId, Long orderId,
            Long userId, String studentName, String studentEmail,
            Long courseId, String courseCode, String courseTitle,
            String reason, int totalSessions, int usedSessions,
            BigDecimal paidAmount, BigDecimal unitPrice,
            BigDecimal deductedAmount, BigDecimal refundAmount,
            String requestStatus, String refundStatus,
            Long reviewedBy, LocalDateTime reviewedAt, String reviewNote,
            LocalDateTime createdAt
    ) {
        public static CancellationRequestDto from(CancellationRequest r) {
            return new CancellationRequestDto(
                    r.getId(), r.getEnrollmentId(), r.getOrderId(),
                    r.getUser().getId(), r.getUser().getFullName(), r.getUser().getEmail(),
                    r.getCourse().getId(), r.getCourse().getCode(), r.getCourse().getTitle(),
                    r.getReason(), r.getTotalSessions(), r.getUsedSessions(),
                    r.getPaidAmount(), r.getUnitPrice(),
                    r.getDeductedAmount(), r.getRefundAmount(),
                    r.getRequestStatus(), r.getRefundStatus(),
                    r.getReviewedBy(), r.getReviewedAt(), r.getReviewNote(),
                    r.getCreatedAt()
            );
        }
    }

    @Transactional(readOnly = true)
    public RefundCalculation previewCancellation(Long userId, Long enrollmentId) {
        CourseEnrollment enrollment = requireOwnedActiveEnrollment(userId, enrollmentId);
        return calculateProratedRefund(enrollment);
    }

    /**
     * Rule 1-7: Hội viên gửi yêu cầu hủy gói khi gói còn hiệu lực.
     * KHÔNG tự động hủy gói — chỉ tạo bản ghi PENDING_APPROVAL chờ nhân viên có thẩm quyền duyệt.
     */
    @Transactional
    public CancellationRequestDto submitCancellationRequest(Long userId, Long enrollmentId, String reason) {
        CourseEnrollment enrollment = requireOwnedActiveEnrollment(userId, enrollmentId);

        if (cancellationRepository.existsByEnrollmentIdAndRequestStatus(enrollmentId, "PENDING_APPROVAL")) {
            throw new BusinessException("Gói/khóa học này đang có yêu cầu hủy chờ phê duyệt", HttpStatus.CONFLICT);
        }

        RefundCalculation calc = calculateProratedRefund(enrollment);

        CancellationRequest req = new CancellationRequest();
        req.setEnrollmentId(enrollment.getId());
        req.setOrderId(enrollment.getOrderId());
        req.setUser(enrollment.getUser());
        req.setCourse(enrollment.getCourse());
        req.setReason(reason != null && !reason.isBlank() ? reason.trim() : "Hội viên gửi yêu cầu hủy gói");
        req.setTotalSessions(calc.totalSessions());
        req.setUsedSessions(calc.usedSessions());
        req.setPaidAmount(calc.paidAmount());
        req.setUnitPrice(calc.unitPrice());
        req.setDeductedAmount(calc.deductedAmount());
        req.setRefundAmount(calc.refundAmount());
        req.setRequestStatus("PENDING_APPROVAL");
        req.setRefundStatus(calc.refundAmount().compareTo(BigDecimal.ZERO) > 0 ? "PENDING" : "NO_REFUND");
        req = cancellationRepository.save(req);

        // Rule 7: Gói KHÔNG bị hủy ngay lúc gửi yêu cầu — vẫn giữ ACTIVE chờ phê duyệt!
        notifyReviewers(
                "Yêu cầu hủy gói mới cần phê duyệt",
                "Hội viên " + enrollment.getUser().getFullName() + " yêu cầu hủy gói '" + enrollment.getCourse().getTitle()
                        + "' (Đã dùng " + calc.usedSessions() + "/" + calc.totalSessions()
                        + ", hoàn dự kiến " + calc.refundAmount().stripTrailingZeros().toPlainString() + " VND)."
        );

        return CancellationRequestDto.from(req);
    }

    @Transactional(readOnly = true)
    public List<CancellationRequestDto> listMyRequests(Long userId) {
        return cancellationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(CancellationRequestDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CancellationRequestDto> listAllRequests(String status) {
        return cancellationRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> status == null || status.isBlank() || r.getRequestStatus().equalsIgnoreCase(status.trim()))
                .map(CancellationRequestDto::from).toList();
    }

    /**
     * Rule 5, 6, 7: Nhân viên có thẩm quyền (ACCOUNTANT / ADMIN) phê duyệt yêu cầu hủy.
     * Cập nhật gói sang CANCELLED (chặn sử dụng tiếp), lưu lịch sử khấu trừ & hoàn tiền.
     */
    @Transactional
    public CancellationRequestDto approveRequest(AuthPrincipal actor, Long requestId, String reviewNote) {
        CancellationRequest req = cancellationRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu hủy gói"));
        if (!"PENDING_APPROVAL".equalsIgnoreCase(req.getRequestStatus())) {
            throw new BusinessException("Yêu cầu hủy gói này đã được xử lý trước đó", HttpStatus.CONFLICT);
        }

        CourseEnrollment enrollment = enrollmentRepository.findById(req.getEnrollmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy gói/quyền học tương ứng"));

        // Recalculate using latest actual session usage at approval time
        RefundCalculation calc = calculateProratedRefund(enrollment);
        req.setTotalSessions(calc.totalSessions());
        req.setUsedSessions(calc.usedSessions());
        req.setPaidAmount(calc.paidAmount());
        req.setUnitPrice(calc.unitPrice());
        req.setDeductedAmount(calc.deductedAmount());
        req.setRefundAmount(calc.refundAmount());

        boolean hasRefund = calc.refundAmount().compareTo(BigDecimal.ZERO) > 0;
        req.setRequestStatus("APPROVED");
        req.setRefundStatus(hasRefund ? "REFUNDED" : "NO_REFUND");
        req.setReviewedBy(actor.getId());
        req.setReviewedAt(LocalDateTime.now());
        req.setReviewNote(reviewNote != null && !reviewNote.isBlank() ? reviewNote.trim() : "Đã phê duyệt yêu cầu hủy gói");
        req = cancellationRepository.save(req);

        // Rule 5: Chuyển trạng thái gói sang CANCELLED và không cho tiếp tục sử dụng
        enrollment.setStatus("CANCELLED");
        enrollment.setRevokedReason("Đã hủy gói theo yêu cầu #" + req.getId()
                + " (Đã dùng " + calc.usedSessions() + "/" + calc.totalSessions()
                + ", hoàn " + calc.refundAmount().stripTrailingZeros().toPlainString() + " VND)");
        enrollmentRepository.save(enrollment);

        final Long approvedReqId = req.getId();
        if (req.getOrderId() != null && hasRefund) {
            orderRepository.findById(req.getOrderId()).ifPresent(order -> {
                if (List.of("PAID", "COMPLETED").contains(order.getStatus().toUpperCase())) {
                    order.setStatus("REFUNDED");
                    order.setNote("Hoàn tiền theo yêu cầu hủy gói #" + approvedReqId + ": " + calc.refundAmount().stripTrailingZeros().toPlainString() + " VND");
                    orderRepository.save(order);
                }
            });
        }

        auditLogService.record(actor, "APPROVE_CANCELLATION", "CANCELLATION_REQUEST", req.getId(),
                "Phê duyệt hủy gói '" + req.getCourse().getCode() + "' cho " + req.getUser().getEmail()
                        + " | đã dùng=" + calc.usedSessions() + "/" + calc.totalSessions()
                        + " | khấu trừ=" + calc.deductedAmount() + " | hoàn=" + calc.refundAmount());

        notificationService.notify(req.getUser().getId(), "CANCELLATION_APPROVED",
                "Yêu cầu hủy gói đã được phê duyệt",
                "Gói '" + req.getCourse().getTitle() + "' đã chuyển sang trạng thái Đã hủy. "
                        + (hasRefund
                        ? ("Số tiền hoàn: " + calc.refundAmount().stripTrailingZeros().toPlainString() + " VND (đã khấu trừ " + calc.deductedAmount().stripTrailingZeros().toPlainString() + " VND).")
                        : "Do đã sử dụng hết số buổi nên không phát sinh khoản tiền hoàn."));

        return CancellationRequestDto.from(req);
    }

    @Transactional
    public CancellationRequestDto rejectRequest(AuthPrincipal actor, Long requestId, String reviewNote) {
        CancellationRequest req = cancellationRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu hủy gói"));
        if (!"PENDING_APPROVAL".equalsIgnoreCase(req.getRequestStatus())) {
            throw new BusinessException("Yêu cầu hủy gói này đã được xử lý trước đó", HttpStatus.CONFLICT);
        }
        String note = reviewNote != null && !reviewNote.isBlank() ? reviewNote.trim() : "Yêu cầu hủy gói không được phê duyệt";
        req.setRequestStatus("REJECTED");
        req.setRefundStatus("REJECTED");
        req.setReviewedBy(actor.getId());
        req.setReviewedAt(LocalDateTime.now());
        req.setReviewNote(note);
        req = cancellationRepository.save(req);

        auditLogService.record(actor, "REJECT_CANCELLATION", "CANCELLATION_REQUEST", req.getId(),
                "Từ chối hủy gói '" + req.getCourse().getCode() + "' của " + req.getUser().getEmail() + ": " + note);

        notificationService.notify(req.getUser().getId(), "CANCELLATION_REJECTED",
                "Yêu cầu hủy gói bị từ chối",
                "Yêu cầu hủy gói '" + req.getCourse().getTitle() + "' không được duyệt. Lý do: " + note + ". Bạn vẫn có thể tiếp tục sử dụng gói.");

        return CancellationRequestDto.from(req);
    }

    private CourseEnrollment requireOwnedActiveEnrollment(Long userId, Long enrollmentId) {
        CourseEnrollment e = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy gói/khóa học đã đăng ký"));
        if (!Objects.equals(e.getUser().getId(), userId)) {
            throw new BusinessException("Bạn không có quyền thao tác trên gói học của tài khoản khác", HttpStatus.FORBIDDEN);
        }
        if (!"ACTIVE".equalsIgnoreCase(e.getStatus())) {
            throw new BusinessException("Chỉ được gửi yêu cầu hủy khi gói vẫn còn hiệu lực (trạng thái hiện tại: " + e.getStatus() + ")");
        }
        if (e.getExpiresAt() != null && e.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Gói/khóa học này đã hết hạn, không thể gửi yêu cầu hủy");
        }
        return e;
    }

    private RefundCalculation calculateProratedRefund(CourseEnrollment enrollment) {
        int totalSessions = (int) Math.max(1, lessonRepository.countByCourseIdAndStatus(enrollment.getCourse().getId(), "PUBLISHED"));
        List<LessonProgress> progresses = progressRepository.findByEnrollmentId(enrollment.getId());
        int usedSessions = (int) progresses.stream()
                .filter(lp -> Boolean.TRUE.equals(lp.getCompleted()) || (lp.getWatchedSeconds() != null && lp.getWatchedSeconds() > 0))
                .count();
        if (usedSessions > totalSessions) {
            usedSessions = totalSessions;
        }

        BigDecimal paidAmount = BigDecimal.ZERO;
        if (enrollment.getOrderId() != null) {
            paidAmount = orderRepository.findById(enrollment.getOrderId())
                    .map(CourseOrder::getFinalAmount)
                    .orElse(BigDecimal.ZERO);
        }

        BigDecimal unitPrice = paidAmount.divide(BigDecimal.valueOf(totalSessions), 2, RoundingMode.HALF_UP);
        BigDecimal deductedAmount;
        BigDecimal refundAmount;
        String explanation;

        if (usedSessions == 0) {
            // Rule 4: Chưa sử dụng buổi nào -> hoàn toàn bộ số tiền đã thanh toán
            deductedAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            refundAmount = paidAmount.setScale(2, RoundingMode.HALF_UP);
            explanation = "Chưa sử dụng buổi nào: hoàn lại 100% số tiền thực tế đã thanh toán.";
        } else if (usedSessions >= totalSessions) {
            // Rule 5: Đã sử dụng hết số buổi -> không phát sinh khoản tiền hoàn
            deductedAmount = paidAmount.setScale(2, RoundingMode.HALF_UP);
            refundAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            explanation = "Đã sử dụng hết toàn bộ số buổi của gói: không phát sinh khoản tiền hoàn.";
        } else {
            // Rule 2 & 3: Đã dùng 1 phần -> khấu trừ theo đơn giá TB, hoàn = đã thanh toán - khấu trừ
            deductedAmount = unitPrice.multiply(BigDecimal.valueOf(usedSessions)).setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
            if (deductedAmount.compareTo(paidAmount) > 0) {
                deductedAmount = paidAmount.setScale(2, RoundingMode.HALF_UP);
            }
            refundAmount = paidAmount.subtract(deductedAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            explanation = "Đã sử dụng " + usedSessions + "/" + totalSessions + " buổi: khấu trừ theo đơn giá trung bình mỗi buổi và hoàn phần còn lại.";
        }

        return new RefundCalculation(
                enrollment.getId(), enrollment.getCourse().getId(), enrollment.getCourse().getTitle(),
                totalSessions, usedSessions, paidAmount.setScale(2, RoundingMode.HALF_UP),
                unitPrice, deductedAmount, refundAmount, explanation
        );
    }

    private void notifyReviewers(String title, String message) {
        List<User> reviewers = new java.util.ArrayList<>();
        reviewers.addAll(userRepository.findByRoleCode("ACCOUNTANT"));
        reviewers.addAll(userRepository.findByRoleCode("ADMIN"));
        for (User u : reviewers) {
            notificationService.notify(u.getId(), "CANCELLATION_REQUEST", title, message);
        }
    }
}

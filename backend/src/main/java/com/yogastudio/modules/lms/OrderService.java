package com.yogastudio.modules.lms;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.catalog.PromotionService;
import com.yogastudio.modules.payments.Payment;
import com.yogastudio.modules.payments.PaymentRepository;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private final CourseOrderRepository orderRepository;
    private final OnlineCourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final PromotionService promotionService;
    private final EnrollmentService enrollmentService;
    private final PaymentRepository paymentRepository;
    private final AuditLogService auditLogService;

    public OrderService(CourseOrderRepository orderRepository,
                        OnlineCourseRepository courseRepository,
                        CourseEnrollmentRepository enrollmentRepository,
                        UserRepository userRepository,
                        PromotionService promotionService,
                        EnrollmentService enrollmentService,
                        PaymentRepository paymentRepository,
                        AuditLogService auditLogService) {
        this.orderRepository = orderRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.promotionService = promotionService;
        this.enrollmentService = enrollmentService;
        this.paymentRepository = paymentRepository;
        this.auditLogService = auditLogService;
    }

    /**
     * SRS 2.11: Đặt mua khóa học Online.
     * - Chặn khóa ngừng bán / DRAFT / chưa cấu hình giá.
     * - Cảnh báo nếu giá đã thay đổi so với expectedPrice.
     * - Xử lý đơn PENDING đang tồn tại.
     * - Snapshot giá tại thời điểm đặt mua + mã đơn duy nhất.
     */
    @Transactional
    public LmsDtos.OrderDto createOrder(Long userId, LmsDtos.CreateOrderRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản học viên"));
        OnlineCourse course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học Online"));

        if (!"PUBLISHED".equalsIgnoreCase(course.getStatus())) {
            throw new BusinessException("Khóa học hiện đang ngừng bán hoặc chưa mở bán, không thể tạo đơn hàng mới", HttpStatus.BAD_REQUEST);
        }
        BigDecimal effectivePrice = course.getEffectivePrice();
        if (effectivePrice == null) {
            throw new BusinessException("Khóa học chưa được cấu hình học phí. Vui lòng liên hệ trung tâm để được tư vấn.", HttpStatus.BAD_REQUEST);
        }
        if (req.expectedPrice() != null && effectivePrice.compareTo(req.expectedPrice()) != 0) {
            throw new BusinessException("Giá khóa học đã thay đổi thành " + effectivePrice.stripTrailingZeros().toPlainString()
                    + " VND. Vui lòng xác nhận lại giá mới trước khi đặt mua.", HttpStatus.CONFLICT);
        }

        Optional<CourseEnrollment> existingEnroll = enrollmentRepository.findByUserIdAndCourseId(userId, course.getId());
        if (existingEnroll.isPresent() && "ACTIVE".equalsIgnoreCase(existingEnroll.get().getStatus())
                && (existingEnroll.get().getExpiresAt() == null || existingEnroll.get().getExpiresAt().isAfter(LocalDateTime.now()))) {
            throw new BusinessException("Bạn đã sở hữu quyền học khóa học này rồi", HttpStatus.CONFLICT);
        }

        Optional<CourseOrder> existingPending = orderRepository
                .findFirstByUserIdAndCourseIdAndStatusInOrderByCreatedAtDesc(userId, course.getId(), List.of("PENDING", "AWAITING_VERIFICATION"));
        if (existingPending.isPresent() && !Boolean.TRUE.equals(req.createNewIfPendingExists())) {
            return LmsDtos.OrderDto.from(existingPending.get());
        }

        PromotionService.DiscountResult discount = promotionService.applyPromotion(req.promotionCode(), effectivePrice, course.getId());

        CourseOrder order = new CourseOrder();
        order.setOrderCode("ORD-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        order.setUser(user);
        order.setCourse(course);
        order.setCourseTitleSnapshot(course.getTitle());
        order.setOriginalPriceSnapshot(course.getPrice());
        order.setEffectivePriceSnapshot(effectivePrice);
        order.setDiscountAmount(discount.discountAmount());
        order.setFinalAmount(discount.finalAmount());
        order.setPromotionCode(discount.code());
        order.setStatus("PENDING");
        order = orderRepository.save(order);

        return LmsDtos.OrderDto.from(order);
    }

    @Transactional(readOnly = true)
    public List<LmsDtos.OrderDto> listMyOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(LmsDtos.OrderDto::from).toList();
    }

    @Transactional(readOnly = true)
    public LmsDtos.OrderDto getMyOrder(Long userId, String orderCode) {
        CourseOrder order = orderRepository.findByOrderCodeIgnoreCase(orderCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (!Objects.equals(order.getUser().getId(), userId)) {
            throw new BusinessException("Bạn không có quyền xem đơn hàng của tài khoản khác", HttpStatus.FORBIDDEN);
        }
        return LmsDtos.OrderDto.from(order);
    }

    @Transactional
    public LmsDtos.OrderDto cancelMyOrder(Long userId, String orderCode) {
        CourseOrder order = orderRepository.findByOrderCodeIgnoreCase(orderCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (!Objects.equals(order.getUser().getId(), userId)) {
            throw new BusinessException("Bạn không có quyền hủy đơn hàng của tài khoản khác", HttpStatus.FORBIDDEN);
        }
        if (!List.of("PENDING", "FAILED", "AWAITING_VERIFICATION").contains(order.getStatus().toUpperCase())) {
            throw new BusinessException("Chỉ có thể hủy đơn hàng đang ở trạng thái chờ thanh toán hoặc chờ đối soát");
        }
        order.setStatus("CANCELLED");
        order.setNote("Học viên tự hủy đơn");
        CourseOrder saved = orderRepository.save(order);

        List<Payment> payments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(saved.getId());
        for (Payment p : payments) {
            if (List.of("PENDING", "PENDING_VERIFICATION", "NEED_MORE_INFO").contains(p.getStatus().toUpperCase())) {
                p.setStatus("CANCELLED");
                p.setVerificationNote("Hủy tự động do học viên hủy đơn hàng");
                paymentRepository.save(p);
            }
        }
        return LmsDtos.OrderDto.from(saved);
    }

    // ===== Admin / Accountant Order Management (SRS 2.18) =====

    @Transactional(readOnly = true)
    public List<LmsDtos.OrderDto> searchOrders(String status, String orderCode, String studentKeyword,
                                               Long courseId, LocalDate fromDate, LocalDate toDate) {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(o -> status == null || status.isBlank() || o.getStatus().equalsIgnoreCase(status.trim()))
                .filter(o -> orderCode == null || orderCode.isBlank()
                        || o.getOrderCode().toLowerCase().contains(orderCode.trim().toLowerCase()))
                .filter(o -> courseId == null || Objects.equals(o.getCourse().getId(), courseId))
                .filter(o -> fromDate == null || !o.getCreatedAt().toLocalDate().isBefore(fromDate))
                .filter(o -> toDate == null || !o.getCreatedAt().toLocalDate().isAfter(toDate))
                .filter(o -> studentKeyword == null || studentKeyword.isBlank()
                        || o.getUser().getFullName().toLowerCase().contains(studentKeyword.trim().toLowerCase())
                        || o.getUser().getEmail().toLowerCase().contains(studentKeyword.trim().toLowerCase()))
                .map(LmsDtos.OrderDto::from)
                .toList();
    }

    @Transactional
    public LmsDtos.OrderDto refundOrder(AuthPrincipal actor, Long orderId, String reason) {
        CourseOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (!List.of("PAID", "COMPLETED").contains(order.getStatus().toUpperCase())) {
            throw new BusinessException("Chỉ có thể hoàn tiền cho đơn hàng đã thanh toán");
        }
        String note = reason != null && !reason.isBlank() ? reason.trim() : "Hoàn tiền theo chính sách";
        order.setStatus("REFUNDED");
        order.setNote(note);
        order = orderRepository.save(order);

        enrollmentService.revokeByOrderId(actor, order.getId(), "Đơn hàng đã được hoàn tiền: " + note);
        auditLogService.record(actor, "REFUND_ORDER", "ORDER", order.getId(),
                "Hoàn tiền đơn " + order.getOrderCode() + " số tiền " + order.getFinalAmount() + " — " + note);
        return LmsDtos.OrderDto.from(order);
    }
}

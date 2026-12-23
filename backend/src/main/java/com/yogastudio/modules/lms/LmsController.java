package com.yogastudio.modules.lms;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "05. Khóa học Online, Đặt mua, Kích hoạt, Học bài & Tiến độ (SRS 2.10, 2.11, 2.14, 2.15, 2.16)")
public class LmsController {

    private final CourseService courseService;
    private final OrderService orderService;
    private final EnrollmentService enrollmentService;
    private final CourseReviewService reviewService;
    private final CancellationService cancellationService;

    public LmsController(CourseService courseService,
                         OrderService orderService,
                         EnrollmentService enrollmentService,
                         CourseReviewService reviewService,
                         CancellationService cancellationService) {
        this.courseService = courseService;
        this.orderService = orderService;
        this.enrollmentService = enrollmentService;
        this.reviewService = reviewService;
        this.cancellationService = cancellationService;
    }

    // ===== 2.10 Danh mục & Chi tiết Khóa học Online (Public) =====

    @GetMapping("/courses")
    @Operation(summary = "Xem danh mục & tìm kiếm khóa học Yoga Online công khai (SRS 2.10)")
    public ApiResponse<List<LmsDtos.CourseSummaryDto>> listPublicCourses(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(courseService.listPublicCourses(category, keyword));
    }

    @GetMapping("/courses/{idOrSlug}")
    @Operation(summary = "Xem chi tiết khóa học Online (giá, video giới thiệu, mục lục — không lộ URL bài trả phí) (SRS 2.10)")
    public ApiResponse<LmsDtos.CourseDetailDto> getPublicCourseDetail(@PathVariable String idOrSlug) {
        return ApiResponse.ok(courseService.getPublicCourseDetail(idOrSlug));
    }

    // ===== 2.11 Đặt mua Khóa học Online (Student) =====

    @PostMapping("/orders")
    @Operation(summary = "Học viên tạo đơn đặt mua khóa học Online (snapshot giá, áp mã ưu đãi) (SRS 2.11)")
    public ApiResponse<LmsDtos.OrderDto> createOrder(@AuthenticationPrincipal AuthPrincipal user,
                                                     @Valid @RequestBody LmsDtos.CreateOrderRequest req) {
        return ApiResponse.ok(orderService.createOrder(user.getId(), req), "Tạo đơn hàng thành công");
    }

    @GetMapping("/orders/my")
    @Operation(summary = "Xem danh sách đơn hàng của tài khoản hiện tại (SRS 1.4.1)")
    public ApiResponse<List<LmsDtos.OrderDto>> listMyOrders(@AuthenticationPrincipal AuthPrincipal user) {
        return ApiResponse.ok(orderService.listMyOrders(user.getId()));
    }

    @GetMapping("/orders/{orderCode}")
    @Operation(summary = "Xem chi tiết 1 đơn hàng của tài khoản hiện tại")
    public ApiResponse<LmsDtos.OrderDto> getMyOrder(@AuthenticationPrincipal AuthPrincipal user,
                                                    @PathVariable String orderCode) {
        return ApiResponse.ok(orderService.getMyOrder(user.getId(), orderCode));
    }

    @PatchMapping("/orders/{orderCode}/cancel")
    @Operation(summary = "Hủy đơn hàng đang ở trạng thái chờ thanh toán")
    public ApiResponse<LmsDtos.OrderDto> cancelMyOrder(@AuthenticationPrincipal AuthPrincipal user,
                                                       @PathVariable String orderCode) {
        return ApiResponse.ok(orderService.cancelMyOrder(user.getId(), orderCode), "Đã hủy đơn hàng");
    }

    // ===== 2.14 & 2.15 Kích hoạt mã & Xem khóa học đã đăng ký =====

    @PostMapping("/enrollments/activate-code")
    @Operation(summary = "Kích hoạt quyền học bằng mã kích hoạt (SRS 2.14)")
    public ApiResponse<LmsDtos.EnrollmentDto> activateByCode(@AuthenticationPrincipal AuthPrincipal user,
                                                             @Valid @RequestBody LmsDtos.ActivateCodeRequest req) {
        return ApiResponse.ok(enrollmentService.activateByCode(user.getId(), req.code()),
                "Kích hoạt khóa học thành công!");
    }

    @GetMapping("/enrollments/my")
    @Operation(summary = "Xem danh sách khóa học Online đã đăng ký của tài khoản hiện tại (SRS 2.15)")
    public ApiResponse<List<LmsDtos.EnrollmentDto>> listMyEnrollments(@AuthenticationPrincipal AuthPrincipal user) {
        return ApiResponse.ok(enrollmentService.listMyEnrollments(user.getId()));
    }

    // ===== 2.16 Học bài, Phát video có bảo vệ & Tiến độ học =====

    @GetMapping("/courses/{courseId}/curriculum")
    @Operation(summary = "Xem cấu trúc chương/bài học & tiến độ của khóa đã đăng ký (SRS 2.16)")
    public ApiResponse<LmsDtos.CurriculumResponse> getCurriculum(@AuthenticationPrincipal AuthPrincipal user,
                                                                 @PathVariable Long courseId) {
        return ApiResponse.ok(enrollmentService.getCurriculum(user.getId(), courseId));
    }

    @GetMapping("/lessons/{lessonId}/play")
    @Operation(summary = "Phát video bài học (kiểm tra quyền học & trả signed URL/token có thời hạn) (SRS 2.16)")
    public ApiResponse<LmsDtos.VideoPlaybackResponse> playLesson(@AuthenticationPrincipal AuthPrincipal user,
                                                                 @PathVariable Long lessonId) {
        return ApiResponse.ok(enrollmentService.playLesson(user.getId(), lessonId));
    }

    @PostMapping("/lessons/{lessonId}/progress")
    @Operation(summary = "Ghi nhận tiến độ học bài và cập nhật % hoàn thành khóa học (SRS 1.3.20, 2.16)")
    public ApiResponse<Map<String, Object>> updateProgress(@AuthenticationPrincipal AuthPrincipal user,
                                                           @PathVariable Long lessonId,
                                                           @RequestBody LmsDtos.ProgressUpdateRequest req) {
        return ApiResponse.ok(enrollmentService.updateProgress(user.getId(), lessonId, req), "Đã lưu tiến độ học tập");
    }

    // ===== Đánh giá thực tế từ Học viên đã mua & tham gia học =====

    @GetMapping("/courses/{courseId}/reviews")
    @Operation(summary = "Xem danh sách đánh giá thực tế và điểm trung bình của khóa học")
    public ApiResponse<CourseReviewService.ReviewSummaryDto> listCourseReviews(@PathVariable Long courseId) {
        return ApiResponse.ok(reviewService.getCourseReviews(courseId));
    }

    @GetMapping("/courses/{courseId}/reviews/eligibility")
    @Operation(summary = "Kiểm tra điều kiện gửi đánh giá thực tế (phải đã mua & đã tham gia học ít nhất 1 bài)")
    public ApiResponse<CourseReviewService.ReviewEligibilityDto> checkReviewEligibility(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable Long courseId) {
        return ApiResponse.ok(reviewService.checkEligibility(user.getId(), courseId));
    }

    @PostMapping("/courses/{courseId}/reviews")
    @Operation(summary = "Học viên đã mua và tham gia học gửi/cập nhật đánh giá thực tế (1-5 sao)")
    public ApiResponse<CourseReviewService.ReviewItemDto> submitCourseReview(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable Long courseId,
            @Valid @RequestBody LmsDtos.SubmitReviewRequest req) {
        return ApiResponse.ok(reviewService.submitReview(user.getId(), courseId, req.rating(), req.comment()),
                "Đã lưu đánh giá thực tế của bạn");
    }

    // ===== Yêu cầu hủy gói & hoàn tiền theo số buổi đã sử dụng =====

    @GetMapping("/enrollments/{enrollmentId}/cancel-preview")
    @Operation(summary = "Xem trước bảng tính khấu trừ theo số buổi đã sử dụng và số tiền hoàn dự kiến")
    public ApiResponse<CancellationService.RefundCalculation> previewCancellation(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable Long enrollmentId) {
        return ApiResponse.ok(cancellationService.previewCancellation(user.getId(), enrollmentId));
    }

    @PostMapping("/enrollments/{enrollmentId}/cancel-request")
    @Operation(summary = "Hội viên gửi yêu cầu hủy gói khi còn hiệu lực (không tự hủy, chờ phê duyệt)")
    public ApiResponse<CancellationService.CancellationRequestDto> submitCancelRequest(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable Long enrollmentId,
            @RequestBody(required = false) LmsDtos.CancelEnrollmentRequest req) {
        String reason = req != null ? req.reason() : null;
        return ApiResponse.ok(cancellationService.submitCancellationRequest(user.getId(), enrollmentId, reason),
                "Đã gửi yêu cầu hủy gói. Gói vẫn giữ hiệu lực cho đến khi nhân viên có thẩm quyền phê duyệt.");
    }

    @GetMapping("/cancellation-requests/my")
    @Operation(summary = "Xem lịch sử yêu cầu hủy gói, số buổi đã dùng, khấu trừ và trạng thái hoàn tiền")
    public ApiResponse<List<CancellationService.CancellationRequestDto>> listMyCancellationRequests(
            @AuthenticationPrincipal AuthPrincipal user) {
        return ApiResponse.ok(cancellationService.listMyRequests(user.getId()));
    }
}

package com.yogastudio.modules.lms;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "08. Quản trị Khóa học Online, Bài giảng, Mã kích hoạt & Đơn hàng (SRS 1.3.23, 1.3.24, 2.17, 2.18)")
public class AdminLmsController {

    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final OrderService orderService;
    private final CancellationService cancellationService;

    public AdminLmsController(CourseService courseService,
                              EnrollmentService enrollmentService,
                              OrderService orderService,
                              CancellationService cancellationService) {
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
        this.orderService = orderService;
        this.cancellationService = cancellationService;
    }

    // ===== Quản trị Khóa học & Bài học (COURSE_MANAGER / ADMIN — tách khỏi ACCOUNTANT & CONTENT_EDITOR) =====

    @GetMapping("/courses")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Danh sách toàn bộ khóa học Online (kể cả DRAFT/DISCONTINUED)")
    public ApiResponse<List<LmsDtos.CourseSummaryDto>> listAllCourses() {
        return ApiResponse.ok(courseService.listAllCourses());
    }

    @PostMapping("/courses")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Course Manager / Admin tạo khóa học Online mới (SRS 2.17)")
    public ApiResponse<LmsDtos.CourseSummaryDto> createCourse(@AuthenticationPrincipal AuthPrincipal actor,
                                                              @Valid @RequestBody LmsDtos.CourseRequest req) {
        return ApiResponse.ok(courseService.createCourse(actor, req), "Tạo khóa học Online thành công");
    }

    @PutMapping("/courses/{id}")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Cập nhật khóa học Online (có kiểm tra version chống ghi đè đồng thời)")
    public ApiResponse<LmsDtos.CourseSummaryDto> updateCourse(@AuthenticationPrincipal AuthPrincipal actor,
                                                              @PathVariable Long id,
                                                              @Valid @RequestBody LmsDtos.CourseRequest req) {
        return ApiResponse.ok(courseService.updateCourse(actor, id, req), "Cập nhật khóa học Online thành công");
    }

    @PatchMapping("/courses/{id}/status")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Đổi trạng thái khóa học Online (DRAFT | PUBLISHED | DISCONTINUED)")
    public ApiResponse<LmsDtos.CourseSummaryDto> changeCourseStatus(@AuthenticationPrincipal AuthPrincipal actor,
                                                                    @PathVariable Long id,
                                                                    @RequestParam String status) {
        return ApiResponse.ok(courseService.changeCourseStatus(actor, id, status), "Đã cập nhật trạng thái khóa học");
    }

    @PostMapping("/courses/{courseId}/modules")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Thêm chương/module mới cho khóa học Online")
    public ApiResponse<CourseModule> createModule(@AuthenticationPrincipal AuthPrincipal actor,
                                                  @PathVariable Long courseId,
                                                  @Valid @RequestBody LmsDtos.ModuleRequest req) {
        return ApiResponse.ok(courseService.createModule(actor, courseId, req), "Thêm chương học thành công");
    }

    @PostMapping("/modules/{moduleId}/lessons")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Thêm bài học & video mới vào chương học")
    public ApiResponse<CourseLesson> createLesson(@AuthenticationPrincipal AuthPrincipal actor,
                                                  @PathVariable Long moduleId,
                                                  @Valid @RequestBody LmsDtos.LessonRequest req) {
        return ApiResponse.ok(courseService.createLesson(actor, moduleId, req), "Thêm bài học thành công");
    }

    @PutMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Cập nhật bài học / URL video / trạng thái bài học")
    public ApiResponse<CourseLesson> updateLesson(@AuthenticationPrincipal AuthPrincipal actor,
                                                  @PathVariable Long lessonId,
                                                  @Valid @RequestBody LmsDtos.LessonRequest req) {
        return ApiResponse.ok(courseService.updateLesson(actor, lessonId, req), "Cập nhật bài học thành công");
    }

    // ===== Mã kích hoạt & Quản lý quyền học =====

    @GetMapping("/activation-codes")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ACCOUNTANT','ADMIN')")
    @Operation(summary = "Danh sách mã kích hoạt khóa học (SRS 1.3.24)")
    public ApiResponse<List<ActivationCode>> listActivationCodes() {
        return ApiResponse.ok(enrollmentService.listActivationCodes());
    }

    @PostMapping("/activation-codes")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ACCOUNTANT','ADMIN')")
    @Operation(summary = "Tạo mã kích hoạt khóa học mới (SRS 2.14)")
    public ApiResponse<ActivationCode> createActivationCode(@AuthenticationPrincipal AuthPrincipal actor,
                                                            @Valid @RequestBody LmsDtos.CreateActivationCodeRequest req) {
        return ApiResponse.ok(enrollmentService.createActivationCode(actor, req), "Tạo mã kích hoạt thành công");
    }

    @GetMapping("/enrollments")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ACCOUNTANT','ADMIN')")
    @Operation(summary = "Danh sách quyền học đã cấp")
    public ApiResponse<List<LmsDtos.EnrollmentDto>> listAllEnrollments() {
        return ApiResponse.ok(enrollmentService.listAllEnrollments());
    }

    @PatchMapping("/enrollments/{id}/revoke")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ACCOUNTANT','ADMIN')")
    @Operation(summary = "Thu hồi quyền học của học viên (SRS 2.15)")
    public ApiResponse<LmsDtos.EnrollmentDto> revokeEnrollment(@AuthenticationPrincipal AuthPrincipal actor,
                                                               @PathVariable Long id,
                                                               @RequestParam(required = false) String reason) {
        return ApiResponse.ok(enrollmentService.revokeEnrollment(actor, id, reason), "Đã thu hồi quyền học");
    }

    // ===== Quản lý Đơn hàng & Hoàn tiền (ACCOUNTANT / ADMIN — SRS 2.18) =====

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN')")
    @Operation(summary = "Accountant / Admin tra cứu & lọc đơn hàng (SRS 2.18)")
    public ApiResponse<List<LmsDtos.OrderDto>> searchOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderCode,
            @RequestParam(required = false) String studentKeyword,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ApiResponse.ok(orderService.searchOrders(status, orderCode, studentKeyword, courseId, fromDate, toDate));
    }

    @PatchMapping("/orders/{id}/refund")
    @PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN')")
    @Operation(summary = "Accountant / Admin xử lý hoàn tiền đơn hàng & thu hồi quyền học (SRS 1.1.2, 2.18)")
    public ApiResponse<LmsDtos.OrderDto> refundOrder(@AuthenticationPrincipal AuthPrincipal actor,
                                                     @PathVariable Long id,
                                                     @RequestParam(required = false) String reason) {
        return ApiResponse.ok(orderService.refundOrder(actor, id, reason), "Đã xử lý hoàn tiền và thu hồi quyền học");
    }

    // ===== Phê duyệt Yêu cầu Hủy gói & Hoàn tiền theo số buổi đã dùng (ACCOUNTANT / ADMIN) =====

    @GetMapping("/cancellation-requests")
    @PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN')")
    @Operation(summary = "Danh sách yêu cầu hủy gói và lịch sử tính khấu trừ / hoàn tiền")
    public ApiResponse<List<CancellationService.CancellationRequestDto>> listCancellationRequests(
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(cancellationService.listAllRequests(status));
    }

    @PatchMapping("/cancellation-requests/{id}/approve")
    @PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN')")
    @Operation(summary = "Phê duyệt yêu cầu hủy gói -> chuyển gói sang CANCELLED, chặn sử dụng tiếp và ghi nhận hoàn tiền")
    public ApiResponse<CancellationService.CancellationRequestDto> approveCancellation(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @RequestBody(required = false) LmsDtos.ReviewCancellationRequest req) {
        String note = req != null ? req.reviewNote() : null;
        return ApiResponse.ok(cancellationService.approveRequest(actor, id, note),
                "Đã phê duyệt hủy gói và cập nhật trạng thái hoàn tiền");
    }

    @PatchMapping("/cancellation-requests/{id}/reject")
    @PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN')")
    @Operation(summary = "Từ chối yêu cầu hủy gói (giữ nguyên hiệu lực gói cho hội viên)")
    public ApiResponse<CancellationService.CancellationRequestDto> rejectCancellation(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @RequestBody(required = false) LmsDtos.ReviewCancellationRequest req) {
        String note = req != null ? req.reviewNote() : null;
        return ApiResponse.ok(cancellationService.rejectRequest(actor, id, note),
                "Đã từ chối yêu cầu hủy gói");
    }
}

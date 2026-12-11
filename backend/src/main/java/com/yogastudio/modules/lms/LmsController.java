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
@Tag(name = "05. Khóa học Online, Mã kích hoạt, Quyền học, Phát Video bảo vệ & Tiến độ (SRS 2.10, 2.14, 2.15, 2.16)")
public class LmsController {

    private final CourseService courseService;
    private final EnrollmentService enrollmentService;

    public LmsController(CourseService courseService, EnrollmentService enrollmentService) {
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }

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
}

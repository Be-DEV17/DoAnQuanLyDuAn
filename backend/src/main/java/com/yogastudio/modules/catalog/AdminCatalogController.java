package com.yogastudio.modules.catalog;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "08. Quản trị Lớp trực tiếp, Lịch tập, Đăng ký & Ưu đãi")
public class AdminCatalogController {

    private final CatalogService catalogService;

    public AdminCatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/instructors")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Danh sách toàn bộ HLV")
    public ApiResponse<List<Instructor>> listAllInstructors() {
        return ApiResponse.ok(catalogService.listAllInstructors());
    }

    @PostMapping("/instructors")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Thêm mới HLV")
    public ApiResponse<Instructor> createInstructor(@AuthenticationPrincipal AuthPrincipal actor,
                                                    @Valid @RequestBody CatalogDtos.InstructorRequest req) {
        return ApiResponse.ok(catalogService.createInstructor(actor, req), "Thêm HLV thành công");
    }

    @PutMapping("/instructors/{id}")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Cập nhật thông tin HLV")
    public ApiResponse<Instructor> updateInstructor(@AuthenticationPrincipal AuthPrincipal actor,
                                                    @PathVariable Long id,
                                                    @Valid @RequestBody CatalogDtos.InstructorRequest req) {
        return ApiResponse.ok(catalogService.updateInstructor(actor, id, req), "Cập nhật HLV thành công");
    }

    @GetMapping("/classes")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','CONTENT_EDITOR','ADMIN')")
    @Operation(summary = "Danh sách toàn bộ lớp trực tiếp (kể cả DRAFT / CLOSED_ENROLLMENT)")
    public ApiResponse<List<CatalogDtos.YogaClassDto>> listAllClasses() {
        return ApiResponse.ok(catalogService.listAllClasses());
    }

    @PostMapping("/classes")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Course Manager / Admin tạo lớp học trực tiếp mới")
    public ApiResponse<CatalogDtos.YogaClassDto> createClass(@AuthenticationPrincipal AuthPrincipal actor,
                                                             @Valid @RequestBody CatalogDtos.YogaClassRequest req) {
        return ApiResponse.ok(catalogService.createClass(actor, req), "Tạo lớp học thành công");
    }

    @PutMapping("/classes/{id}")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Cập nhật lớp học trực tiếp (có kiểm tra xung đột đồng thời qua version)")
    public ApiResponse<CatalogDtos.YogaClassDto> updateClass(@AuthenticationPrincipal AuthPrincipal actor,
                                                             @PathVariable Long id,
                                                             @Valid @RequestBody CatalogDtos.YogaClassRequest req) {
        return ApiResponse.ok(catalogService.updateClass(actor, id, req), "Cập nhật lớp học thành công");
    }

    @DeleteMapping("/classes/{id}")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Đóng tuyển sinh lớp học trực tiếp")
    public ApiResponse<Void> closeClass(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        catalogService.closeClassEnrollment(actor, id);
        return ApiResponse.ok(null, "Đã chuyển lớp sang trạng thái ngừng tuyển sinh");
    }

    @GetMapping("/schedules")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','CONTENT_EDITOR','ADMIN')")
    @Operation(summary = "Danh sách toàn bộ lịch tập / lịch khai giảng")
    public ApiResponse<List<CatalogDtos.ScheduleDto>> listAllSchedules() {
        return ApiResponse.ok(catalogService.listAllSchedules());
    }

    @GetMapping("/registrations")
    @PreAuthorize("hasAnyRole('CONSULTANT','COURSE_MANAGER','ACCOUNTANT','ADMIN')")
    @Operation(summary = "Danh sách đăng ký lớp tập trung đa kênh (lọc theo lớp, HLV, kênh, trạng thái, ngày)")
    public ApiResponse<List<CatalogDtos.AdminClassRegistrationDto>> listAllRegistrations(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Long scheduleId,
            @RequestParam(required = false) Long instructorId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate) {
        return ApiResponse.ok(catalogService.listAdminRegistrations(
                classId, scheduleId, instructorId, status, paymentStatus, channel, keyword, fromDate, toDate));
    }

    @PostMapping("/registrations")
    @PreAuthorize("hasAnyRole('CONSULTANT','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Nhân viên đăng ký lớp trực tiếp cho hội viên (từ quầy hoặc hội thoại Messenger/Zalo)")
    public ApiResponse<CatalogDtos.AdminClassRegistrationDto> staffCreateRegistration(
            @AuthenticationPrincipal AuthPrincipal actor,
            @Valid @RequestBody CatalogDtos.StaffCreateRegistrationRequest req) {
        return ApiResponse.ok(catalogService.staffCreateRegistration(actor, req), "Đăng ký lớp cho hội viên thành công");
    }

    @PatchMapping("/registrations/{id}/confirm")
    @PreAuthorize("hasAnyRole('CONSULTANT','COURSE_MANAGER','ACCOUNTANT','ADMIN')")
    @Operation(summary = "Nhân viên xác nhận thanh toán và giữ chỗ đăng ký lớp")
    public ApiResponse<CatalogDtos.AdminClassRegistrationDto> staffConfirmRegistration(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @RequestBody(required = false) CatalogDtos.StaffConfirmRegistrationRequest req) {
        return ApiResponse.ok(catalogService.staffConfirmRegistration(actor, id, req), "Đã xác nhận đăng ký lớp");
    }

    @PatchMapping("/registrations/{id}/cancel")
    @PreAuthorize("hasAnyRole('CONSULTANT','COURSE_MANAGER','ACCOUNTANT','ADMIN')")
    @Operation(summary = "Nhân viên hủy đăng ký lớp và đồng bộ lại chỗ trống ngay lập tức")
    public ApiResponse<CatalogDtos.AdminClassRegistrationDto> staffCancelRegistration(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @RequestBody(required = false) CatalogDtos.StaffCancelRegistrationRequest req) {
        return ApiResponse.ok(catalogService.staffCancelRegistration(actor, id, req), "Đã hủy đăng ký và mở lại chỗ trống");
    }

    @PatchMapping("/registrations/{id}/switch-schedule")
    @PreAuthorize("hasAnyRole('CONSULTANT','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Nhân viên đổi lịch lớp cho hội viên (đồng bộ chỗ trống cả 2 lịch)")
    public ApiResponse<CatalogDtos.AdminClassRegistrationDto> staffSwitchSchedule(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @Valid @RequestBody CatalogDtos.SwitchScheduleRequest req) {
        return ApiResponse.ok(catalogService.staffSwitchSchedule(actor, id, req), "Đã đổi lịch học thành công");
    }

    @PostMapping("/schedules")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Tạo lịch tập / lịch khai giảng mới")
    public ApiResponse<CatalogDtos.ScheduleDto> createSchedule(@AuthenticationPrincipal AuthPrincipal actor,
                                                               @Valid @RequestBody CatalogDtos.ScheduleRequest req) {
        return ApiResponse.ok(catalogService.createSchedule(actor, req), "Tạo lịch tập thành công");
    }

    @PutMapping("/schedules/{id}")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Cập nhật lịch tập")
    public ApiResponse<CatalogDtos.ScheduleDto> updateSchedule(@AuthenticationPrincipal AuthPrincipal actor,
                                                               @PathVariable Long id,
                                                               @Valid @RequestBody CatalogDtos.ScheduleRequest req) {
        return ApiResponse.ok(catalogService.updateSchedule(actor, id, req), "Cập nhật lịch tập thành công");
    }

    @DeleteMapping("/schedules/{id}")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Hủy lịch tập")
    public ApiResponse<Void> cancelSchedule(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        catalogService.cancelSchedule(actor, id);
        return ApiResponse.ok(null, "Đã hủy lịch tập");
    }

    @GetMapping("/promotions")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','CONTENT_EDITOR','ADMIN')")
    @Operation(summary = "Danh sách tất cả chương trình khuyến mãi / voucher")
    public ApiResponse<List<Promotion>> listAllPromotions() {
        return ApiResponse.ok(catalogService.listAllPromotions());
    }

    @PostMapping("/promotions")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Tạo chương trình khuyến mãi / voucher mới (SRS 1.3.25)")
    public ApiResponse<Promotion> createPromotion(@AuthenticationPrincipal AuthPrincipal actor,
                                                  @Valid @RequestBody CatalogDtos.PromotionRequest req) {
        return ApiResponse.ok(catalogService.createPromotion(actor, req), "Tạo khuyến mãi thành công");
    }

    @PutMapping("/promotions/{id}")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Cập nhật chương trình khuyến mãi / voucher")
    public ApiResponse<Promotion> updatePromotion(@AuthenticationPrincipal AuthPrincipal actor,
                                                  @PathVariable Long id,
                                                  @Valid @RequestBody CatalogDtos.PromotionRequest req) {
        return ApiResponse.ok(catalogService.updatePromotion(actor, id, req), "Cập nhật khuyến mãi thành công");
    }

    @DeleteMapping("/promotions/{id}")
    @PreAuthorize("hasAnyRole('COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Tạm ngưng chương trình khuyến mãi")
    public ApiResponse<Void> deactivatePromotion(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        catalogService.deactivatePromotion(actor, id);
        return ApiResponse.ok(null, "Đã tạm ngưng khuyến mãi");
    }
}

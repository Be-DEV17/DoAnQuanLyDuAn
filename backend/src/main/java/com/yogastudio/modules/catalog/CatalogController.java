package com.yogastudio.modules.catalog;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.common.PageResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "02. Lớp Yoga Trực tiếp, Lịch tập, Đội ngũ HLV & Ưu đãi (SRS 2.2, 2.3, 1.3.2, 1.3.8)")
public class CatalogController {

    private final CatalogService catalogService;
    private final PromotionService promotionService;

    public CatalogController(CatalogService catalogService, PromotionService promotionService) {
        this.catalogService = catalogService;
        this.promotionService = promotionService;
    }

    @GetMapping("/instructors")
    @Operation(summary = "Xem đội ngũ huấn luyện viên & cấp độ HLV (SRS 1.3.2)")
    public ApiResponse<List<Instructor>> listInstructors() {
        return ApiResponse.ok(catalogService.listActiveInstructors());
    }

    @GetMapping("/classes")
    @Operation(summary = "Xem danh sách lớp học/khóa học Yoga trực tiếp công khai (SRS 2.2)")
    public ApiResponse<List<CatalogDtos.YogaClassDto>> listClasses(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long instructorId) {
        return ApiResponse.ok(catalogService.listPublicClasses(category, level, keyword, instructorId));
    }

    @GetMapping("/classes/paged")
    @Operation(summary = "Xem danh sách lớp học trực tiếp có phân trang (SRS 2.2)")
    public ApiResponse<PageResponse<CatalogDtos.YogaClassDto>> listClassesPaged(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long instructorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(catalogService.listPublicClassesPaged(category, level, keyword, instructorId, page, size));
    }

    @GetMapping("/classes/{id}")
    @Operation(summary = "Xem chi tiết lớp học trực tiếp (ẩn lớp DRAFT, hiển thị 'Liên hệ' nếu chưa cấu hình giá)")
    public ApiResponse<CatalogDtos.YogaClassDto> getClassDetail(@PathVariable Long id) {
        return ApiResponse.ok(catalogService.getPublicClassDetail(id));
    }

    @GetMapping("/schedules")
    @Operation(summary = "Xem lịch tập / lịch khai giảng (SRS 2.3)")
    public ApiResponse<List<CatalogDtos.ScheduleDto>> listSchedules(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String location) {
        return ApiResponse.ok(catalogService.listSchedules(from, to, classId, location));
    }

    @GetMapping("/schedules/my")
    @Operation(summary = "Danh sách lịch lớp trực tiếp học viên đã đăng ký & trạng thái thanh toán")
    public ApiResponse<List<CatalogDtos.ClassRegistrationDto>> mySchedules(@AuthenticationPrincipal AuthPrincipal user) {
        return ApiResponse.ok(catalogService.listMyRegisteredSchedules(user.getId()));
    }

    @PostMapping("/schedules/{scheduleId}/register")
    @Operation(summary = "Học viên đăng ký tham gia lịch lớp trực tiếp (hỗ trợ áp mã ưu đãi & chọn thanh toán online)")
    public ApiResponse<CatalogDtos.ClassRegistrationDto> registerSchedule(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable Long scheduleId,
            @RequestBody(required = false) CatalogDtos.RegisterScheduleRequest req) {
        return ApiResponse.ok(catalogService.registerForSchedule(user.getId(), scheduleId, req),
                "Đăng ký tham gia lớp thành công!");
    }

    @PostMapping("/schedules/{scheduleId}/pay")
    @Operation(summary = "Thanh toán online / chuyển khoản / tiền mặt cho gói lớp trực tiếp đã đăng ký")
    public ApiResponse<CatalogDtos.ClassRegistrationDto> payScheduleRegistration(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable Long scheduleId,
            @RequestBody(required = false) CatalogDtos.PayScheduleRequest req) {
        return ApiResponse.ok(catalogService.payClassRegistration(user.getId(), scheduleId, req),
                "Đã cập nhật thanh toán cho gói lớp học!");
    }

    @DeleteMapping("/schedules/{scheduleId}/register")
    @Operation(summary = "Học viên hủy đăng ký lịch lớp trực tiếp (tự động hoàn lại chỗ trống thật)")
    public ApiResponse<CatalogDtos.ClassRegistrationDto> cancelScheduleRegistration(
            @AuthenticationPrincipal AuthPrincipal user,
            @PathVariable Long scheduleId) {
        return ApiResponse.ok(catalogService.cancelScheduleRegistration(user.getId(), scheduleId),
                "Đã hủy đăng ký lịch lớp thành công");
    }

    @GetMapping("/promotions/active")
    @Operation(summary = "Danh sách chương trình ưu đãi & mã giảm giá đang hiệu lực (SRS 1.3.8)")
    public ApiResponse<List<Promotion>> listActivePromotions() {
        return ApiResponse.ok(promotionService.listActive());
    }

    @GetMapping("/promotions/preview")
    @Operation(summary = "Kiểm tra áp dụng mã giảm giá trước khi đặt mua (SRS 1.3.25)")
    public ApiResponse<PromotionService.DiscountResult> previewPromotion(
            @RequestParam String code,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) Long courseId) {
        return ApiResponse.ok(promotionService.previewDiscount(code, amount, courseId));
    }
}

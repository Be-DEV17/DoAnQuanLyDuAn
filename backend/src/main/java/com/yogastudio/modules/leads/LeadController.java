package com.yogastudio.modules.leads;

import com.yogastudio.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "03. Đăng ký Tư vấn, Khóa miễn phí 7 ngày & Liên hệ (SRS 2.4, 2.5, 2.7, 1.3.9)")
public class LeadController {

    private final LeadService leadService;

    public LeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @PostMapping("/leads/consultation")
    @Operation(summary = "Khách truy cập gửi đăng ký tư vấn khóa học (SRS 2.4)")
    public ApiResponse<Lead> submitConsultation(@Valid @RequestBody LeadDtos.ConsultationRequest req) {
        return ApiResponse.ok(leadService.submitConsultation(req),
                "Đã tiếp nhận yêu cầu tư vấn thành công. Bộ phận tư vấn sẽ liên hệ với bạn sớm nhất!");
    }

    @PostMapping("/free-courses/7-days/register")
    @Operation(summary = "Đăng ký nhận khóa học miễn phí 7 ngày (SRS 2.5 — chống trùng & gửi email 7 video)")
    public ApiResponse<Lead> registerFree7Days(@Valid @RequestBody LeadDtos.FreeCourse7DaysRequest req) {
        return ApiResponse.ok(leadService.registerFree7DaysCourse(req),
                "Đăng ký khóa học miễn phí 7 ngày thành công! Vui lòng kiểm tra email để nhận hướng dẫn chuỗi 7 video.");
    }

    @PostMapping("/contacts")
    @Operation(summary = "Gửi yêu cầu liên hệ trung tâm (SRS 2.7)")
    public ApiResponse<Lead> submitContact(@Valid @RequestBody LeadDtos.ContactRequest req) {
        return ApiResponse.ok(leadService.submitContact(req),
                "Đã tiếp nhận yêu cầu liên hệ của bạn thành công.");
    }

    @PostMapping("/recruitment/apply")
    @Operation(summary = "Gửi thông tin ứng tuyển vị trí tuyển dụng (SRS 1.3.9)")
    public ApiResponse<Lead> applyRecruitment(@Valid @RequestBody LeadDtos.RecruitmentApplyRequest req) {
        return ApiResponse.ok(leadService.submitRecruitment(req),
                "Đã tiếp nhận hồ sơ ứng tuyển của bạn.");
    }
}

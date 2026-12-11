package com.yogastudio.modules.reporting;

import com.yogastudio.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/reports")
@Tag(name = "09. Quản lý Lead, Đơn hàng & Báo cáo (SRS 1.3.26, 2.18)")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','COURSE_MANAGER','CONSULTANT')")
    @Operation(summary = "Báo cáo tổng hợp: Lead, Học viên, Đơn hàng, Doanh thu đã xác nhận tách riêng Đơn hủy/Hoàn tiền & Tiến độ học (SRS 1.3.26, 2.18)")
    public ApiResponse<Map<String, Object>> summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ApiResponse.ok(reportService.buildSummaryReport(fromDate, toDate));
    }
}

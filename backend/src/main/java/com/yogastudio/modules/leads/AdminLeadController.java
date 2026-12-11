package com.yogastudio.modules.leads;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/leads")
@PreAuthorize("hasAnyRole('CONSULTANT','ADMIN')")
@Tag(name = "09. Quản lý Lead, Đơn hàng & Báo cáo (SRS 1.3.21, 2.18)")
public class AdminLeadController {

    private final LeadService leadService;

    public AdminLeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @GetMapping
    @Operation(summary = "Consultant / Admin lọc & tra cứu Lead theo loại, trạng thái, nguồn, thời gian (SRS 2.18)")
    public ApiResponse<List<Lead>> searchLeads(
            @RequestParam(required = false) String leadType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(leadService.searchLeads(leadType, status, source, fromDate, toDate, keyword));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Consultant cập nhật trạng thái chăm sóc và ghi chú liên hệ (SRS 2.18)")
    public ApiResponse<Lead> updateLead(@AuthenticationPrincipal AuthPrincipal actor,
                                        @PathVariable Long id,
                                        @RequestBody LeadDtos.UpdateLeadRequest req) {
        return ApiResponse.ok(leadService.updateLeadCare(actor, id, req), "Cập nhật chăm sóc Lead thành công");
    }
}

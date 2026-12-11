package com.yogastudio.modules.audit;

import com.yogastudio.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/audit-logs")
@Tag(name = "11. Nhật ký Hệ thống & Phân quyền (SRS 1.3.27, 2.13, 2.17, 2.18)")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin tra cứu nhật ký thao tác hệ thống")
    public ApiResponse<List<AuditLog>> listAuditLogs(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) Long actorId) {
        return ApiResponse.ok(auditLogService.listRecent(entityType, actorId));
    }
}

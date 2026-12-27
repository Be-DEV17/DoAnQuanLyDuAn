package com.yogastudio.modules.imports;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/imports/members")
@Tag(name = "14. Nhập danh sách Hội viên & Gói tập (Excel / CSV)")
public class AdminImportController {

    private final MemberImportService importService;

    public AdminImportController(MemberImportService importService) {
        this.importService = importService;
    }

    @GetMapping("/template")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','COURSE_MANAGER')")
    @Operation(summary = "Tải tệp mẫu nhập hội viên và gói đang sử dụng (.csv hoặc .xlsx)")
    public ResponseEntity<byte[]> downloadTemplate(@RequestParam(defaultValue = "xlsx") String format) {
        if ("csv".equalsIgnoreCase(format)) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"zenflow_members_template.csv\"")
                    .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                    .body(importService.buildCsvTemplate());
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"zenflow_members_template.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(importService.buildXlsxTemplate());
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','COURSE_MANAGER')")
    @Operation(summary = "Kiểm tra hợp lệ từng dòng trước khi nhập dữ liệu Excel/CSV")
    public ApiResponse<MemberImportDtos.ImportReportResponse> preview(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(importService.preview(file), "Đã kiểm tra dữ liệu tệp nhập");
    }

    @PostMapping(value = "/commit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','COURSE_MANAGER')")
    @Operation(summary = "Thực hiện nhập hàng loạt hội viên và gói tập từ Excel/CSV")
    public ApiResponse<MemberImportDtos.ImportReportResponse> commit(
            @AuthenticationPrincipal AuthPrincipal actor,
            @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(importService.commit(actor, file), "Hoàn tất nhập dữ liệu hội viên & gói tập");
    }
}

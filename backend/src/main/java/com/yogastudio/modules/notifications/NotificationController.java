package com.yogastudio.modules.notifications;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "10. Thông báo & Nhật ký Email (SRS 2.4, 2.5, 2.14)")
public class NotificationController {

    private final NotificationService notificationService;
    private final EmailLogRepository emailLogRepository;

    public NotificationController(NotificationService notificationService,
                                  EmailLogRepository emailLogRepository) {
        this.notificationService = notificationService;
        this.emailLogRepository = emailLogRepository;
    }

    @GetMapping("/my")
    @Operation(summary = "Danh sách thông báo của người dùng hiện tại")
    public ApiResponse<Map<String, Object>> myNotifications(@AuthenticationPrincipal AuthPrincipal user) {
        List<NotificationService.NotificationDto> items = notificationService.listForUser(user.getId());
        long unread = notificationService.unreadCount(user.getId());
        return ApiResponse.ok(Map.of("items", items, "unreadCount", unread));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Đánh dấu 1 thông báo đã đọc")
    public ApiResponse<Void> markRead(@AuthenticationPrincipal AuthPrincipal user, @PathVariable Long id) {
        notificationService.markRead(user.getId(), id);
        return ApiResponse.ok(null, "Đã đánh dấu đã đọc");
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Đánh dấu đã đọc tất cả thông báo")
    public ApiResponse<Void> markAllRead(@AuthenticationPrincipal AuthPrincipal user) {
        notificationService.markAllRead(user.getId());
        return ApiResponse.ok(null, "Đã đọc tất cả thông báo");
    }

    @GetMapping("/emails")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','ACCOUNTANT')")
    @Operation(summary = "Nhân sự xem nhật ký email (7 ngày miễn phí, cấp quyền, khôi phục mật khẩu)")
    public ApiResponse<List<EmailLog>> listEmailLogs(@RequestParam(required = false) String email) {
        List<EmailLog> logs = (email != null && !email.isBlank())
                ? emailLogRepository.findByRecipientEmailIgnoreCaseOrderBySentAtDesc(email.trim())
                : emailLogRepository.findTop50ByOrderBySentAtDesc();
        return ApiResponse.ok(logs);
    }
}

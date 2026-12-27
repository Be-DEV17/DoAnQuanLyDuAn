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
@Tag(name = "10. Thông báo, Nhắc lịch học & Nhật ký Email")
public class NotificationController {

    private final NotificationService notificationService;
    private final EmailLogRepository emailLogRepository;
    private final ClassReminderScheduler reminderScheduler;

    public NotificationController(NotificationService notificationService,
                                  EmailLogRepository emailLogRepository,
                                  ClassReminderScheduler reminderScheduler) {
        this.notificationService = notificationService;
        this.emailLogRepository = emailLogRepository;
        this.reminderScheduler = reminderScheduler;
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
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','ACCOUNTANT','COURSE_MANAGER')")
    @Operation(summary = "Xem nhật ký gửi email tự động (xác nhận đăng ký, đổi/hủy lớp, nhắc lịch, kích hoạt khóa)")
    public ApiResponse<List<EmailLog>> listEmailLogs(@RequestParam(required = false) String email) {
        List<EmailLog> logs = (email != null && !email.isBlank())
                ? emailLogRepository.findByRecipientEmailIgnoreCaseOrderBySentAtDesc(email.trim())
                : emailLogRepository.findTop50ByOrderBySentAtDesc();
        return ApiResponse.ok(logs);
    }

    @PostMapping("/reminders/run-now")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','COURSE_MANAGER')")
    @Operation(summary = "Chạy gửi email & thông báo nhắc lịch cho các buổi tập sắp diễn ra")
    public ApiResponse<Map<String, Object>> runRemindersNow(
            @RequestParam(defaultValue = "48") int hoursAhead) {
        int sent = reminderScheduler.dispatchUpcomingClassReminders(hoursAhead);
        return ApiResponse.ok(Map.of("sentCount", sent, "hoursAhead", hoursAhead),
                sent > 0 ? "Đã gửi " + sent + " thông báo nhắc lịch học" : "Không có buổi tập nào cần nhắc thêm trong khung giờ này");
    }
}

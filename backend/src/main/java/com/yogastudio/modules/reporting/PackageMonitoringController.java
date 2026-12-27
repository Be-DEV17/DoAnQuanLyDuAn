package com.yogastudio.modules.reporting;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.catalog.ClassSchedule;
import com.yogastudio.modules.catalog.ClassScheduleRepository;
import com.yogastudio.modules.lms.CourseEnrollment;
import com.yogastudio.modules.lms.CourseEnrollmentRepository;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/admin/monitoring")
@Tag(name = "15. Theo dõi Gói tập & Cảnh báo Lớp gần đầy")
public class PackageMonitoringController {

    private final CourseEnrollmentRepository enrollmentRepository;
    private final ClassScheduleRepository scheduleRepository;
    private final AuditLogService auditLogService;

    public PackageMonitoringController(CourseEnrollmentRepository enrollmentRepository,
                                       ClassScheduleRepository scheduleRepository,
                                       AuditLogService auditLogService) {
        this.enrollmentRepository = enrollmentRepository;
        this.scheduleRepository = scheduleRepository;
        this.auditLogService = auditLogService;
    }

    public record PackageAlertDto(
            Long enrollmentId,
            Long userId,
            String memberName,
            String memberEmail,
            String memberPhone,
            Long courseId,
            String courseCode,
            String courseTitle,
            String status,
            String grantSource,
            Integer totalSessions,
            Integer usedSessions,
            Integer remainingSessions,
            Integer progressPercent,
            LocalDateTime grantedAt,
            LocalDateTime expiresAt,
            Long daysUntilExpiry,
            String alertLevel,   // EXPIRED, EXPIRING_SOON, LOW_SESSIONS, NORMAL
            String alertMessage
    ) {}

    public record ScheduleCapacityAlertDto(
            Long scheduleId,
            Long classId,
            String classCode,
            String className,
            String instructorName,
            LocalDate scheduleDate,
            LocalTime startTime,
            LocalTime endTime,
            String location,
            Integer capacity,
            Integer enrolledCount,
            int availableSlots,
            int fillPercent,
            String status,
            String alertLevel // FULL, NEARLY_FULL, NORMAL
    ) {}

    public record MonitoringSummaryDto(
            long totalActivePackages,
            long expiringSoonCount,
            long lowSessionsCount,
            long nearlyFullClassesCount,
            long fullClassesCount
    ) {}

    public record PackageAndSlotMonitoringResponse(
            MonitoringSummaryDto summary,
            List<PackageAlertDto> packages,
            List<ScheduleCapacityAlertDto> schedules
    ) {}

    public record UpdateEnrollmentSessionsRequest(
            Integer totalSessions,
            Integer usedSessions,
            LocalDate expiresDate
    ) {}

    @GetMapping("/packages-and-slots")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','COURSE_MANAGER','ACCOUNTANT')")
    @Operation(summary = "Theo dõi số buổi còn lại của gói tập, cảnh báo gói sắp hết hạn và lớp gần đầy")
    @Transactional(readOnly = true)
    public ApiResponse<PackageAndSlotMonitoringResponse> getPackagesAndSlots(
            @RequestParam(defaultValue = "7") int expiringDays,
            @RequestParam(defaultValue = "2") int lowSessionsThreshold,
            @RequestParam(defaultValue = "80") int nearlyFullPercent) {

        LocalDateTime now = LocalDateTime.now();
        List<PackageAlertDto> packages = enrollmentRepository.findAllByOrderByGrantedAtDesc().stream()
                .filter(e -> !"REVOKED".equalsIgnoreCase(e.getStatus()))
                .map(e -> toPackageAlert(e, now, expiringDays, lowSessionsThreshold))
                .sorted(Comparator.comparingInt((PackageAlertDto p) -> alertPriority(p.alertLevel()))
                        .thenComparing(PackageAlertDto::grantedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        LocalDate today = LocalDate.now();
        List<ScheduleCapacityAlertDto> schedules = scheduleRepository.findAll().stream()
                .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus())
                        && !"EXPIRED".equalsIgnoreCase(s.getStatus())
                        && !s.getScheduleDate().isBefore(today))
                .map(s -> toScheduleAlert(s, nearlyFullPercent))
                .sorted(Comparator.comparingInt(ScheduleCapacityAlertDto::fillPercent).reversed()
                        .thenComparing(ScheduleCapacityAlertDto::scheduleDate))
                .toList();

        long activePkgs = packages.stream().filter(p -> "ACTIVE".equalsIgnoreCase(p.status())).count();
        long expiringCount = packages.stream()
                .filter(p -> "EXPIRING_SOON".equals(p.alertLevel()) || "EXPIRED".equals(p.alertLevel())).count();
        long lowSessCount = packages.stream().filter(p -> "LOW_SESSIONS".equals(p.alertLevel())).count();
        long nearlyFullCount = schedules.stream()
                .filter(s -> "NEARLY_FULL".equals(s.alertLevel()) || "FULL".equals(s.alertLevel())).count();
        long fullCount = schedules.stream().filter(s -> "FULL".equals(s.alertLevel())).count();

        MonitoringSummaryDto summary = new MonitoringSummaryDto(
                activePkgs, expiringCount, lowSessCount, nearlyFullCount, fullCount
        );
        return ApiResponse.ok(new PackageAndSlotMonitoringResponse(summary, packages, schedules));
    }

    @PatchMapping("/enrollments/{id}/sessions")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','COURSE_MANAGER')")
    @Operation(summary = "Cập nhật số buổi sử dụng / hạn dùng gói tập của hội viên")
    @Transactional
    public ApiResponse<PackageAlertDto> updateEnrollmentSessions(
            @AuthenticationPrincipal AuthPrincipal actor,
            @PathVariable Long id,
            @RequestBody UpdateEnrollmentSessionsRequest req) {
        CourseEnrollment e = enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy gói tập của hội viên"));
        if (req.totalSessions() != null) {
            if (req.totalSessions() < 0) throw new BusinessException("Tổng số buổi phải >= 0");
            e.setTotalSessions(req.totalSessions());
        }
        if (req.usedSessions() != null) {
            if (req.usedSessions() < 0) throw new BusinessException("Số buổi đã dùng phải >= 0");
            if (e.getTotalSessions() != null && req.usedSessions() > e.getTotalSessions()) {
                throw new BusinessException("Số buổi đã dùng không thể vượt quá tổng số buổi của gói");
            }
            e.setUsedSessions(req.usedSessions());
            if (e.getTotalSessions() != null && e.getTotalSessions() > 0) {
                e.setProgressPercent(Math.min(100, (req.usedSessions() * 100) / e.getTotalSessions()));
            }
        }
        if (req.expiresDate() != null) {
            e.setExpiresAt(req.expiresDate().atTime(23, 59, 59));
        }
        e = enrollmentRepository.save(e);
        auditLogService.record(actor, "UPDATE_PACKAGE_SESSIONS", "COURSE_ENROLLMENT", e.getId(),
                "Cập nhật buổi tập gói #" + e.getId() + " (" + e.getUsedSessions() + "/" + e.getTotalSessions() + ")");
        return ApiResponse.ok(toPackageAlert(e, LocalDateTime.now(), 7, 2), "Đã cập nhật số buổi gói tập");
    }

    private PackageAlertDto toPackageAlert(CourseEnrollment e, LocalDateTime now, int expiringDays, int lowThreshold) {
        Integer remaining = e.getRemainingSessions();
        Long daysLeft = e.getExpiresAt() != null ? ChronoUnit.DAYS.between(now.toLocalDate(), e.getExpiresAt().toLocalDate()) : null;

        String alertLevel = "NORMAL";
        String alertMessage = "Đang hoạt động bình thường";
        if (daysLeft != null && daysLeft < 0) {
            alertLevel = "EXPIRED";
            alertMessage = "Gói đã quá hạn " + Math.abs(daysLeft) + " ngày";
        } else if (remaining != null && remaining <= 0) {
            alertLevel = "LOW_SESSIONS";
            alertMessage = "Đã dùng hết số buổi trong gói";
        } else if (daysLeft != null && daysLeft <= expiringDays) {
            alertLevel = "EXPIRING_SOON";
            alertMessage = daysLeft == 0 ? "Hết hạn trong hôm nay" : "Còn " + daysLeft + " ngày hết hạn";
        } else if (remaining != null && remaining <= lowThreshold) {
            alertLevel = "LOW_SESSIONS";
            alertMessage = "Chỉ còn " + remaining + " buổi tập";
        }

        return new PackageAlertDto(
                e.getId(),
                e.getUser().getId(),
                e.getUser().getFullName(),
                e.getUser().getEmail(),
                e.getUser().getPhone(),
                e.getCourse().getId(),
                e.getCourse().getCode(),
                e.getCourse().getTitle(),
                e.getStatus(),
                e.getGrantSource(),
                e.getTotalSessions(),
                e.getUsedSessions(),
                remaining,
                e.getProgressPercent(),
                e.getGrantedAt(),
                e.getExpiresAt(),
                daysLeft,
                alertLevel,
                alertMessage
        );
    }

    private ScheduleCapacityAlertDto toScheduleAlert(ClassSchedule s, int nearlyFullPercent) {
        int cap = Math.max(1, s.getCapacity() != null ? s.getCapacity() : 1);
        int enrolled = s.getEnrolledCount() != null ? s.getEnrolledCount() : 0;
        int fillPercent = Math.min(100, (int) Math.round((enrolled * 100.0) / cap));
        String level = "NORMAL";
        if (enrolled >= cap || "FULL".equalsIgnoreCase(s.getStatus())) {
            level = "FULL";
        } else if (fillPercent >= nearlyFullPercent) {
            level = "NEARLY_FULL";
        }
        return new ScheduleCapacityAlertDto(
                s.getId(),
                s.getYogaClass().getId(),
                s.getYogaClass().getCode(),
                s.getYogaClass().getName(),
                s.getInstructor() != null ? s.getInstructor().getFullName() : "HLV ZenflowYOGA",
                s.getScheduleDate(),
                s.getStartTime(),
                s.getEndTime(),
                s.getLocation(),
                s.getCapacity(),
                enrolled,
                s.getAvailableSlots(),
                fillPercent,
                s.getStatus(),
                level
        );
    }

    private int alertPriority(String level) {
        return switch (level) {
            case "EXPIRED" -> 0;
            case "EXPIRING_SOON" -> 1;
            case "LOW_SESSIONS" -> 2;
            default -> 3;
        };
    }
}

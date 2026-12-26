package com.yogastudio.modules.lms;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.config.AppProperties;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.notifications.EmailService;
import com.yogastudio.modules.notifications.NotificationService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class EnrollmentService {

    private final CourseEnrollmentRepository enrollmentRepository;
    private final ActivationCodeRepository activationCodeRepository;
    private final OnlineCourseRepository courseRepository;
    private final CourseModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final LessonProgressRepository progressRepository;
    private final CancellationRequestRepository cancellationRequestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final AuditLogService auditLogService;
    private final AppProperties appProperties;

    public EnrollmentService(CourseEnrollmentRepository enrollmentRepository,
                             ActivationCodeRepository activationCodeRepository,
                             OnlineCourseRepository courseRepository,
                             CourseModuleRepository moduleRepository,
                             CourseLessonRepository lessonRepository,
                             LessonProgressRepository progressRepository,
                             CancellationRequestRepository cancellationRequestRepository,
                             UserRepository userRepository,
                             NotificationService notificationService,
                             EmailService emailService,
                             AuditLogService auditLogService,
                             AppProperties appProperties) {
        this.enrollmentRepository = enrollmentRepository;
        this.activationCodeRepository = activationCodeRepository;
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.progressRepository = progressRepository;
        this.cancellationRequestRepository = cancellationRequestRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
        this.auditLogService = auditLogService;
        this.appProperties = appProperties;
    }

    /**
     * SRS 2.14: Cấp quyền học (chống cấp quyền trùng, xác định LIFETIME hoặc số ngày, gửi thông báo & email).
     */
    @Transactional
    public CourseEnrollment grantAccess(User user, OnlineCourse course, Long orderId,
                                        Long activationCodeId, String grantSource, AuthPrincipal actor) {
        Optional<CourseEnrollment> existingOpt = enrollmentRepository.findByUserIdAndCourseId(user.getId(), course.getId());
        if (existingOpt.isPresent()) {
            CourseEnrollment existing = existingOpt.get();
            if ("ACTIVE".equalsIgnoreCase(existing.getStatus())
                    && (existing.getExpiresAt() == null || existing.getExpiresAt().isAfter(LocalDateTime.now()))) {
                // SRS 2.14 Exception Flow: Đã có quyền học -> không tạo trùng, ghi nhận sự kiện lặp
                auditLogService.record(actor, "DUPLICATE_ENROLLMENT_SKIPPED", "COURSE_ENROLLMENT", existing.getId(),
                        "Học viên " + user.getEmail() + " đã có quyền học khóa " + course.getCode() + " (bỏ qua cấp trùng)");
                return existing;
            }
            // Reactivate expired or revoked enrollment
            existing.setStatus("ACTIVE");
            existing.setRevokedReason(null);
            existing.setGrantSource(grantSource);
            if (orderId != null) existing.setOrderId(orderId);
            if (activationCodeId != null) existing.setActivationCodeId(activationCodeId);
            existing.setGrantedAt(LocalDateTime.now());
            existing.setExpiresAt(computeExpiry(course));
            existing = enrollmentRepository.save(existing);
            sendGrantNotifications(user, course, existing);
            return existing;
        }

        CourseEnrollment e = new CourseEnrollment();
        e.setUser(user);
        e.setCourse(course);
        e.setOrderId(orderId);
        e.setActivationCodeId(activationCodeId);
        e.setGrantSource(grantSource);
        e.setStatus("ACTIVE");
        e.setGrantedAt(LocalDateTime.now());
        e.setExpiresAt(computeExpiry(course));
        e.setProgressPercent(0);
        e = enrollmentRepository.save(e);

        auditLogService.record(actor, "GRANT_ENROLLMENT", "COURSE_ENROLLMENT", e.getId(),
                "Cấp quyền học khóa " + course.getCode() + " cho " + user.getEmail() + " nguồn=" + grantSource);
        sendGrantNotifications(user, course, e);
        return e;
    }

    /**
     * SRS 2.14: Học viên kích hoạt khóa học bằng mã kích hoạt.
     */
    @Transactional
    public LmsDtos.EnrollmentDto activateByCode(Long userId, String rawCode) {
        ActivationCode ac = activationCodeRepository.findByCodeIgnoreCase(rawCode.trim())
                .orElseThrow(() -> new BusinessException("Mã kích hoạt không tồn tại", HttpStatus.BAD_REQUEST));
        if (!Boolean.TRUE.equals(ac.getActive())) {
            throw new BusinessException("Mã kích hoạt đã bị vô hiệu hóa");
        }
        if (ac.getExpiresAt() != null && ac.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Mã kích hoạt đã hết hạn");
        }
        if (ac.getUsedCount() >= ac.getMaxUses()) {
            throw new BusinessException("Mã kích hoạt đã được sử dụng hết lượt");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản học viên"));

        Optional<CourseEnrollment> existing = enrollmentRepository.findByUserIdAndCourseId(userId, ac.getCourse().getId());
        if (existing.isPresent() && "ACTIVE".equalsIgnoreCase(existing.get().getStatus())
                && (existing.get().getExpiresAt() == null || existing.get().getExpiresAt().isAfter(LocalDateTime.now()))) {
            throw new BusinessException("Bạn đã có quyền học khóa học này rồi", HttpStatus.CONFLICT);
        }

        ac.setUsedCount(ac.getUsedCount() + 1);
        activationCodeRepository.save(ac);

        CourseEnrollment enrollment = grantAccess(user, ac.getCourse(), null, ac.getId(), "ACTIVATION_CODE", null);
        return LmsDtos.EnrollmentDto.from(enrollment);
    }

    /**
     * SRS 2.15: Xem khóa học đã đăng ký (chỉ trả khóa thuộc tài khoản hiện tại).
     */
    @Transactional
    public List<LmsDtos.EnrollmentDto> listMyEnrollments(Long userId) {
        List<CourseEnrollment> list = enrollmentRepository.findByUserIdOrderByGrantedAtDesc(userId);
        LocalDateTime now = LocalDateTime.now();
        for (CourseEnrollment e : list) {
            if ("ACTIVE".equalsIgnoreCase(e.getStatus()) && e.getExpiresAt() != null && e.getExpiresAt().isBefore(now)) {
                e.setStatus("EXPIRED");
                enrollmentRepository.save(e);
            }
        }
        return list.stream()
                .map(e -> LmsDtos.EnrollmentDto.from(
                        e,
                        cancellationRequestRepository.existsByEnrollmentIdAndRequestStatus(e.getId(), "PENDING_APPROVAL")
                ))
                .toList();
    }

    /**
     * SRS 2.15 & 2.16: Xem cấu trúc chương/bài học của khóa đã đăng ký (bắt buộc có quyền học hợp lệ).
     */
    @Transactional
    public LmsDtos.CurriculumResponse getCurriculum(Long userId, Long courseId) {
        CourseEnrollment enrollment = requireActiveEnrollment(userId, courseId);
        List<LessonProgress> progresses = progressRepository.findByEnrollmentId(enrollment.getId());
        Map<Long, LessonProgress> progMap = new HashMap<>();
        for (LessonProgress lp : progresses) {
            progMap.put(lp.getLessonId(), lp);
        }

        List<CourseModule> modules = moduleRepository.findByCourseIdOrderBySortOrderAscIdAsc(courseId);
        List<LmsDtos.CurriculumModuleDto> modDtos = modules.stream().map(m -> {
            List<LmsDtos.CurriculumLessonDto> lessonDtos = lessonRepository
                    .findByModuleIdOrderBySortOrderAscIdAsc(m.getId()).stream()
                    .filter(l -> !"DRAFT".equalsIgnoreCase(l.getStatus()))
                    .map(l -> {
                        LessonProgress lp = progMap.get(l.getId());
                        return new LmsDtos.CurriculumLessonDto(
                                l.getId(), l.getTitle(), l.getContent(), l.getDurationSeconds(), l.getSortOrder(),
                                Boolean.TRUE.equals(l.getPreviewFree()), l.getStatus(),
                                lp != null && Boolean.TRUE.equals(lp.getCompleted()),
                                lp != null ? lp.getWatchedSeconds() : 0
                        );
                    }).toList();
            return new LmsDtos.CurriculumModuleDto(m.getId(), m.getTitle(), m.getSortOrder(), lessonDtos);
        }).toList();

        return new LmsDtos.CurriculumResponse(
                courseId, enrollment.getCourse().getTitle(), enrollment.getStatus(),
                enrollment.getProgressPercent(), enrollment.getExpiresAt(), modDtos
        );
    }

    /**
     * SRS 2.16: Học bài và phát video có bảo vệ token có thời hạn.
     * - Kiểm tra quyền học (trừ khi previewFree = true).
     * - Kiểm tra bài học đang PUBLISHED và có URL hợp lệ.
     * - Không trả raw URL nếu chưa có quyền; trả signed playback token có thời hạn.
     */
    @Transactional
    public LmsDtos.VideoPlaybackResponse playLesson(Long userId, Long lessonId) {
        CourseLesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học"));

        if ("DRAFT".equalsIgnoreCase(lesson.getStatus())) {
            throw new ResourceNotFoundException("Bài học chưa được xuất bản");
        }
        if ("UNAVAILABLE".equalsIgnoreCase(lesson.getStatus()) || lesson.getVideoUrl() == null || lesson.getVideoUrl().isBlank()) {
            throw new BusinessException("Nội dung video tạm thời không khả dụng. Vui lòng thử lại sau.", HttpStatus.SERVICE_UNAVAILABLE);
        }

        if (!Boolean.TRUE.equals(lesson.getPreviewFree())) {
            requireActiveEnrollment(userId, lesson.getCourseId());
        }

        Optional<LessonProgress> progOpt = progressRepository.findByUserIdAndLessonId(userId, lessonId);
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(appProperties.getVideo().getTokenTtlSeconds());
        long expEpoch = expiresAt.toEpochSecond(ZoneOffset.UTC);
        String token = signVideoToken(userId, lessonId, expEpoch);
        String sep = lesson.getVideoUrl().contains("?") ? "&" : "?";
        String signedUrl = lesson.getVideoUrl() + sep + "token=" + token + "&exp=" + expEpoch;

        return new LmsDtos.VideoPlaybackResponse(
                lesson.getId(), lesson.getCourseId(), lesson.getTitle(), lesson.getContent(),
                lesson.getDurationSeconds(), signedUrl, token, expiresAt,
                progOpt.map(LessonProgress::getWatchedSeconds).orElse(0),
                progOpt.map(p -> Boolean.TRUE.equals(p.getCompleted())).orElse(false)
        );
    }

    /**
     * SRS 1.3.20 & 2.16: Ghi nhận tiến độ học bài và cập nhật % hoàn thành khóa học.
     */
    @Transactional
    public Map<String, Object> updateProgress(Long userId, Long lessonId, LmsDtos.ProgressUpdateRequest req) {
        CourseLesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học"));
        CourseEnrollment enrollment = requireActiveEnrollment(userId, lesson.getCourseId());

        LessonProgress lp = progressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> {
                    LessonProgress created = new LessonProgress();
                    created.setEnrollmentId(enrollment.getId());
                    created.setUserId(userId);
                    created.setLessonId(lessonId);
                    return created;
                });

        if (req.watchedSeconds() != null && req.watchedSeconds() >= 0) {
            lp.setWatchedSeconds(req.watchedSeconds());
        }
        if (req.completed() != null) {
            lp.setCompleted(req.completed());
        } else if (lesson.getDurationSeconds() != null && lesson.getDurationSeconds() > 0
                && lp.getWatchedSeconds() >= (int) (lesson.getDurationSeconds() * 0.8)) {
            lp.setCompleted(true);
        }
        lp.setLastWatchedAt(LocalDateTime.now());
        progressRepository.save(lp);

        long totalLessons = Math.max(1, lessonRepository.countByCourseIdAndStatus(lesson.getCourseId(), "PUBLISHED"));
        long completedCount = progressRepository.countByEnrollmentIdAndCompletedTrue(enrollment.getId());
        int percent = (int) Math.min(100, Math.round((completedCount * 100.0) / totalLessons));
        enrollment.setProgressPercent(percent);
        enrollmentRepository.save(enrollment);

        return Map.of(
                "lessonId", lessonId,
                "watchedSeconds", lp.getWatchedSeconds(),
                "completed", lp.getCompleted(),
                "courseProgressPercent", percent
        );
    }

    // ===== Admin Activation Codes & Enrollment Management =====

    @Transactional
    public ActivationCode createActivationCode(AuthPrincipal actor, LmsDtos.CreateActivationCodeRequest req) {
        OnlineCourse course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học Online"));
        String code = (req.code() != null && !req.code().isBlank())
                ? req.code().trim().toUpperCase()
                : "ACT-" + course.getCode() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        if (activationCodeRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new BusinessException("Mã kích hoạt đã tồn tại", HttpStatus.CONFLICT);
        }
        ActivationCode ac = new ActivationCode();
        ac.setCode(code);
        ac.setCourse(course);
        ac.setMaxUses(req.maxUses() != null && req.maxUses() > 0 ? req.maxUses() : 1);
        ac.setUsedCount(0);
        ac.setExpiresAt(req.expiresAt());
        ac.setActive(true);
        ac.setCreatedBy(actor.getId());
        ac = activationCodeRepository.save(ac);
        auditLogService.record(actor, "CREATE_ACTIVATION_CODE", "ACTIVATION_CODE", ac.getId(),
                "Tạo mã kích hoạt " + ac.getCode() + " cho khóa " + course.getCode());
        return ac;
    }

    @Transactional(readOnly = true)
    public List<ActivationCode> listActivationCodes() {
        return activationCodeRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<LmsDtos.EnrollmentDto> listAllEnrollments() {
        return enrollmentRepository.findAllByOrderByGrantedAtDesc().stream()
                .map(LmsDtos.EnrollmentDto::from).toList();
    }

    @Transactional
    public LmsDtos.EnrollmentDto revokeEnrollment(AuthPrincipal actor, Long enrollmentId, String reason) {
        CourseEnrollment e = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bản ghi quyền học"));
        e.setStatus("REVOKED");
        e.setRevokedReason(reason != null && !reason.isBlank() ? reason.trim() : "Thu hồi theo yêu cầu quản trị");
        e = enrollmentRepository.save(e);
        auditLogService.record(actor, "REVOKE_ENROLLMENT", "COURSE_ENROLLMENT", e.getId(),
                "Thu hồi quyền học khóa " + e.getCourse().getCode() + " của " + e.getUser().getEmail() + ": " + e.getRevokedReason());
        return LmsDtos.EnrollmentDto.from(e);
    }

    @Transactional
    public void revokeByOrderId(AuthPrincipal actor, Long orderId, String reason) {
        enrollmentRepository.findByOrderId(orderId).ifPresent(e -> {
            e.setStatus("REVOKED");
            e.setRevokedReason(reason);
            enrollmentRepository.save(e);
            auditLogService.record(actor, "REVOKE_ENROLLMENT_REFUND", "COURSE_ENROLLMENT", e.getId(),
                    "Thu hồi quyền học do hoàn tiền đơn #" + orderId);
        });
    }

    public CourseEnrollment requireActiveEnrollment(Long userId, Long courseId) {
        CourseEnrollment e = enrollmentRepository.findByUserIdAndCourseId(userId, courseId)
                .orElseThrow(() -> new BusinessException("Bạn chưa đăng ký hoặc chưa được cấp quyền học khóa học này", HttpStatus.FORBIDDEN));
        if ("CANCELLED".equalsIgnoreCase(e.getStatus())) {
            throw new BusinessException("Gói/khóa học này đã bị hủy sau khi phê duyệt yêu cầu hủy và không thể tiếp tục sử dụng", HttpStatus.FORBIDDEN);
        }
        if ("REVOKED".equalsIgnoreCase(e.getStatus())) {
            throw new BusinessException("Quyền học của bạn đã bị thu hồi: " + (e.getRevokedReason() != null ? e.getRevokedReason() : "Liên hệ hỗ trợ"), HttpStatus.FORBIDDEN);
        }
        if ("EXPIRED".equalsIgnoreCase(e.getStatus()) || (e.getExpiresAt() != null && e.getExpiresAt().isBefore(LocalDateTime.now()))) {
            e.setStatus("EXPIRED");
            enrollmentRepository.save(e);
            throw new BusinessException("Quyền học khóa học này đã hết hạn", HttpStatus.FORBIDDEN);
        }
        return e;
    }

    private LocalDateTime computeExpiry(OnlineCourse course) {
        if ("FIXED_DAYS".equalsIgnoreCase(course.getAccessType()) && course.getAccessDurationDays() != null) {
            return LocalDateTime.now().plusDays(course.getAccessDurationDays());
        }
        return null; // LIFETIME
    }

    private void sendGrantNotifications(User user, OnlineCourse course, CourseEnrollment e) {
        String accessInfo = e.getExpiresAt() == null ? "Học mãi mãi" : ("Hiệu lực đến " + e.getExpiresAt().toLocalDate());
        notificationService.notify(user.getId(), "COURSE_ACTIVATED",
                "Kích hoạt khóa học thành công",
                "Bạn đã được cấp quyền học khóa '" + course.getTitle() + "' (" + accessInfo + ").");
        emailService.sendEmail(user.getEmail(),
                "[Yoga Online] Kích hoạt thành công khóa học: " + course.getTitle(),
                "Xin chào " + user.getFullName() + ",\nBạn đã được cấp quyền học khóa '" + course.getTitle()
                        + "' (" + accessInfo + "). Hãy đăng nhập vào mục 'Khóa học đã đăng ký' để bắt đầu học ngay!",
                "COURSE_ACTIVATION");
    }

    private String signVideoToken(Long userId, Long lessonId, long expEpoch) {
        try {
            String payload = userId + ":" + lessonId + ":" + expEpoch;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(appProperties.getVideo().getSigningSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception ex) {
            throw new BusinessException("Không thể tạo token phát video bảo mật", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}

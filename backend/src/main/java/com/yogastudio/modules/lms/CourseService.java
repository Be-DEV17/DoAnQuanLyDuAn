package com.yogastudio.modules.lms;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.catalog.InstructorRepository;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class CourseService {

    private final OnlineCourseRepository courseRepository;
    private final CourseModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final InstructorRepository instructorRepository;
    private final CourseReviewService reviewService;
    private final AuditLogService auditLogService;

    public CourseService(OnlineCourseRepository courseRepository,
                         CourseModuleRepository moduleRepository,
                         CourseLessonRepository lessonRepository,
                         InstructorRepository instructorRepository,
                         CourseReviewService reviewService,
                         AuditLogService auditLogService) {
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.instructorRepository = instructorRepository;
        this.reviewService = reviewService;
        this.auditLogService = auditLogService;
    }

    // ===== Public Online Course Catalog (SRS 2.10 — NEVER expose DRAFT or paid lesson URLs) =====

    @Transactional(readOnly = true)
    public List<LmsDtos.CourseSummaryDto> listPublicCourses(String category, String keyword) {
        Map<Long, CourseReviewService.RatingStats> statsMap = reviewService.computeAllRatingStats();
        return courseRepository.findByStatusInOrderByIdAsc(List.of("PUBLISHED", "DISCONTINUED")).stream()
                .filter(c -> category == null || category.isBlank() || c.getCategory().equalsIgnoreCase(category.trim()))
                .filter(c -> keyword == null || keyword.isBlank()
                        || c.getTitle().toLowerCase().contains(keyword.trim().toLowerCase())
                        || (c.getSummary() != null && c.getSummary().toLowerCase().contains(keyword.trim().toLowerCase())))
                .map(c -> {
                    CourseReviewService.RatingStats st = statsMap.get(c.getId());
                    return LmsDtos.CourseSummaryDto.from(c, st != null ? st.averageRating() : null, st != null ? st.reviewCount() : 0L);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public LmsDtos.CourseDetailDto getPublicCourseDetail(String idOrSlug) {
        OnlineCourse course = idOrSlug.matches("\\d+")
                ? courseRepository.findById(Long.parseLong(idOrSlug))
                        .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học Online"))
                : courseRepository.findBySlugIgnoreCase(idOrSlug.trim())
                        .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học Online"));
        if ("DRAFT".equalsIgnoreCase(course.getStatus())) {
            throw new ResourceNotFoundException("Khóa học chưa được xuất bản");
        }

        List<CourseModule> modules = moduleRepository.findByCourseIdOrderBySortOrderAscIdAsc(course.getId());
        List<LmsDtos.PublicModuleOutlineDto> outline = modules.stream().map(m -> {
            List<LmsDtos.PublicLessonOutlineDto> lessons = lessonRepository
                    .findByModuleIdOrderBySortOrderAscIdAsc(m.getId()).stream()
                    .filter(l -> !"DRAFT".equalsIgnoreCase(l.getStatus()))
                    .map(l -> new LmsDtos.PublicLessonOutlineDto(
                            l.getId(), l.getTitle(), l.getDurationSeconds(), l.getSortOrder(),
                            Boolean.TRUE.equals(l.getPreviewFree()), l.getStatus()))
                    .toList();
            return new LmsDtos.PublicModuleOutlineDto(m.getId(), m.getTitle(), m.getSortOrder(), lessons);
        }).toList();

        CourseReviewService.ReviewSummaryDto revSummary = reviewService.getCourseReviews(course.getId());
        return new LmsDtos.CourseDetailDto(
                LmsDtos.CourseSummaryDto.from(course, revSummary.averageRating(), revSummary.totalReviews()),
                course.getDescription(), outline
        );
    }

    // ===== Admin Course Manager CRUD (SRS 1.3.23, 2.17 — Version Check + Audit Log) =====

    @Transactional(readOnly = true)
    public List<LmsDtos.CourseSummaryDto> listAllCourses() {
        return courseRepository.findAll().stream().map(LmsDtos.CourseSummaryDto::from).toList();
    }

    @Transactional
    public LmsDtos.CourseSummaryDto createCourse(AuthPrincipal actor, LmsDtos.CourseRequest req) {
        if (courseRepository.findByCodeIgnoreCase(req.code().trim()).isPresent()) {
            throw new BusinessException("Mã khóa học đã tồn tại", HttpStatus.CONFLICT);
        }
        if (courseRepository.findBySlugIgnoreCase(req.slug().trim()).isPresent()) {
            throw new BusinessException("Slug khóa học đã tồn tại", HttpStatus.CONFLICT);
        }
        OnlineCourse c = new OnlineCourse();
        applyCourse(c, req);
        c = courseRepository.save(c);
        auditLogService.record(actor, "CREATE_ONLINE_COURSE", "ONLINE_COURSE", c.getId(),
                "Tạo khóa học Online '" + c.getTitle() + "' (" + c.getStatus() + ")");
        return LmsDtos.CourseSummaryDto.from(c);
    }

    @Transactional
    public LmsDtos.CourseSummaryDto updateCourse(AuthPrincipal actor, Long id, LmsDtos.CourseRequest req) {
        OnlineCourse c = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học Online"));
        if (req.version() != null && !Objects.equals(req.version(), c.getVersion())) {
            throw new BusinessException("Khóa học đã bị người khác cập nhật đồng thời. Vui lòng tải lại trước khi lưu.", HttpStatus.CONFLICT);
        }
        applyCourse(c, req);
        c = courseRepository.saveAndFlush(c);
        auditLogService.record(actor, "UPDATE_ONLINE_COURSE", "ONLINE_COURSE", c.getId(),
                "Cập nhật khóa học Online '" + c.getTitle() + "' (" + c.getStatus() + ")");
        return LmsDtos.CourseSummaryDto.from(c);
    }

    @Transactional
    public LmsDtos.CourseSummaryDto changeCourseStatus(AuthPrincipal actor, Long id, String status) {
        OnlineCourse c = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học Online"));
        String st = normalizeCourseStatus(status);
        c.setStatus(st);
        c = courseRepository.save(c);
        auditLogService.record(actor, "CHANGE_COURSE_STATUS", "ONLINE_COURSE", c.getId(),
                "Đổi trạng thái khóa học '" + c.getCode() + "' -> " + st);
        return LmsDtos.CourseSummaryDto.from(c);
    }

    @Transactional
    public CourseModule createModule(AuthPrincipal actor, Long courseId, LmsDtos.ModuleRequest req) {
        courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học"));
        CourseModule m = new CourseModule();
        m.setCourseId(courseId);
        m.setTitle(req.title().trim());
        m.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 1);
        m = moduleRepository.save(m);
        auditLogService.record(actor, "CREATE_MODULE", "COURSE_MODULE", m.getId(),
                "Thêm chương '" + m.getTitle() + "' cho khóa #" + courseId);
        return m;
    }

    @Transactional
    public CourseLesson createLesson(AuthPrincipal actor, Long moduleId, LmsDtos.LessonRequest req) {
        CourseModule m = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chương học"));
        CourseLesson l = new CourseLesson();
        l.setModuleId(m.getId());
        l.setCourseId(m.getCourseId());
        applyLesson(l, req);
        l = lessonRepository.save(l);
        auditLogService.record(actor, "CREATE_LESSON", "COURSE_LESSON", l.getId(),
                "Thêm bài học '" + l.getTitle() + "' cho khóa #" + m.getCourseId());
        return l;
    }

    @Transactional
    public CourseLesson updateLesson(AuthPrincipal actor, Long lessonId, LmsDtos.LessonRequest req) {
        CourseLesson l = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học"));
        if (req.version() != null && !Objects.equals(req.version(), l.getVersion())) {
            throw new BusinessException("Bài học đã bị người khác cập nhật đồng thời. Vui lòng tải lại.", HttpStatus.CONFLICT);
        }
        applyLesson(l, req);
        l = lessonRepository.saveAndFlush(l);
        auditLogService.record(actor, "UPDATE_LESSON", "COURSE_LESSON", l.getId(),
                "Cập nhật bài học '" + l.getTitle() + "' (" + l.getStatus() + ")");
        return l;
    }

    private void applyCourse(OnlineCourse c, LmsDtos.CourseRequest req) {
        c.setCode(req.code().trim().toUpperCase());
        c.setSlug(req.slug().trim().toLowerCase());
        c.setTitle(req.title().trim());
        c.setCategory(req.category().trim().toUpperCase());
        if (req.instructorId() != null) {
            c.setInstructor(instructorRepository.findById(req.instructorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giảng viên")));
        }
        c.setSummary(req.summary());
        c.setDescription(req.description());
        c.setThumbnailUrl(req.thumbnailUrl());
        c.setIntroVideoUrl(req.introVideoUrl());
        c.setPrice(req.price());
        c.setSalePrice(req.salePrice());
        c.setContactForPrice(req.contactForPrice() != null ? req.contactForPrice() : (req.price() == null));
        String accessType = req.accessType() != null && !req.accessType().isBlank()
                ? req.accessType().trim().toUpperCase() : "LIFETIME";
        if (!List.of("LIFETIME", "FIXED_DAYS").contains(accessType)) {
            throw new BusinessException("accessType chỉ chấp nhận LIFETIME hoặc FIXED_DAYS");
        }
        c.setAccessType(accessType);
        c.setAccessDurationDays("FIXED_DAYS".equals(accessType)
                ? (req.accessDurationDays() != null ? req.accessDurationDays() : 90)
                : null);
        c.setStatus(req.status() != null && !req.status().isBlank() ? normalizeCourseStatus(req.status()) : "DRAFT");
    }

    private void applyLesson(CourseLesson l, LmsDtos.LessonRequest req) {
        l.setTitle(req.title().trim());
        l.setContent(req.content());
        l.setVideoUrl(req.videoUrl());
        l.setDurationSeconds(req.durationSeconds() != null ? req.durationSeconds() : 600);
        l.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 1);
        l.setPreviewFree(Boolean.TRUE.equals(req.previewFree()));
        String st = req.status() != null && !req.status().isBlank() ? req.status().trim().toUpperCase() : "PUBLISHED";
        if (!List.of("DRAFT", "PUBLISHED", "UNAVAILABLE").contains(st)) {
            throw new BusinessException("Trạng thái bài học không hợp lệ (DRAFT/PUBLISHED/UNAVAILABLE)");
        }
        l.setStatus(st);
    }

    private String normalizeCourseStatus(String status) {
        String st = status.trim().toUpperCase();
        if (!List.of("DRAFT", "PUBLISHED", "DISCONTINUED").contains(st)) {
            throw new BusinessException("Trạng thái khóa học không hợp lệ (DRAFT/PUBLISHED/DISCONTINUED)");
        }
        return st;
    }
}

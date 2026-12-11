package com.yogastudio.modules.catalog;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.PageResponse;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
public class CatalogService {

    private final InstructorRepository instructorRepository;
    private final YogaClassRepository yogaClassRepository;
    private final ClassScheduleRepository scheduleRepository;
    private final PromotionRepository promotionRepository;
    private final AuditLogService auditLogService;

    public CatalogService(InstructorRepository instructorRepository,
                          YogaClassRepository yogaClassRepository,
                          ClassScheduleRepository scheduleRepository,
                          PromotionRepository promotionRepository,
                          AuditLogService auditLogService) {
        this.instructorRepository = instructorRepository;
        this.yogaClassRepository = yogaClassRepository;
        this.scheduleRepository = scheduleRepository;
        this.promotionRepository = promotionRepository;
        this.auditLogService = auditLogService;
    }

    // ===== Public Catalog (SRS 1.3.2, 2.2, 2.3) =====

    @Transactional(readOnly = true)
    public List<Instructor> listActiveInstructors() {
        return instructorRepository.findByActiveTrueOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.YogaClassDto> listPublicClasses(String category, String level, String keyword, Long instructorId) {
        // SRS 2.2: Chỉ hiển thị lớp công khai (PUBLISHED hoặc CLOSED_ENROLLMENT), KHÔNG hiển thị DRAFT
        return yogaClassRepository.findByPublishStatusInOrderByIdAsc(List.of("PUBLISHED", "CLOSED_ENROLLMENT"))
                .stream()
                .filter(c -> category == null || category.isBlank() || c.getCategory().equalsIgnoreCase(category.trim()))
                .filter(c -> level == null || level.isBlank() || c.getLevel().equalsIgnoreCase(level.trim()))
                .filter(c -> instructorId == null || (c.getInstructor() != null && Objects.equals(c.getInstructor().getId(), instructorId)))
                .filter(c -> keyword == null || keyword.isBlank()
                        || c.getName().toLowerCase().contains(keyword.trim().toLowerCase())
                        || (c.getDescription() != null && c.getDescription().toLowerCase().contains(keyword.trim().toLowerCase())))
                .map(CatalogDtos.YogaClassDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<CatalogDtos.YogaClassDto> listPublicClassesPaged(String category, String level, String keyword,
                                                                         Long instructorId, int page, int size) {
        List<CatalogDtos.YogaClassDto> all = listPublicClasses(category, level, keyword, instructorId);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        int start = safePage * safeSize;
        List<CatalogDtos.YogaClassDto> slice = start >= all.size()
                ? List.of()
                : all.subList(start, Math.min(start + safeSize, all.size()));
        int totalPages = (int) Math.ceil((double) all.size() / safeSize);
        return new PageResponse<>(slice, safePage, safeSize, all.size(), totalPages);
    }

    @Transactional(readOnly = true)
    public CatalogDtos.YogaClassDto getPublicClassDetail(Long id) {
        YogaClass c = yogaClassRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        if ("DRAFT".equalsIgnoreCase(c.getPublishStatus())) {
            throw new ResourceNotFoundException("Lớp học này chưa được công bố");
        }
        return CatalogDtos.YogaClassDto.from(c);
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.ScheduleDto> listSchedules(LocalDate from, LocalDate to, Long classId, String location) {
        LocalDate start = from != null ? from : LocalDate.now().minusDays(1);
        LocalDate end = to != null ? to : LocalDate.now().plusDays(30);
        List<ClassSchedule> raw = (classId != null)
                ? scheduleRepository.findByYogaClassIdOrderByScheduleDateAscStartTimeAsc(classId)
                : scheduleRepository.findByScheduleDateBetweenOrderByScheduleDateAscStartTimeAsc(start, end);
        return raw.stream()
                .filter(s -> !"DRAFT".equalsIgnoreCase(s.getYogaClass().getPublishStatus()))
                .filter(s -> location == null || location.isBlank()
                        || s.getLocation().toLowerCase().contains(location.trim().toLowerCase()))
                .map(CatalogDtos.ScheduleDto::from)
                .toList();
    }

    // ===== Admin CRUD (SRS 2.17 — Version Check + Audit Log) =====

    @Transactional(readOnly = true)
    public List<Instructor> listAllInstructors() { return instructorRepository.findAll(); }

    @Transactional
    public Instructor createInstructor(AuthPrincipal actor, CatalogDtos.InstructorRequest req) {
        Instructor i = new Instructor();
        applyInstructor(i, req);
        i = instructorRepository.save(i);
        auditLogService.record(actor, "CREATE_INSTRUCTOR", "INSTRUCTOR", i.getId(), "Thêm HLV " + i.getFullName());
        return i;
    }

    @Transactional
    public Instructor updateInstructor(AuthPrincipal actor, Long id, CatalogDtos.InstructorRequest req) {
        Instructor i = instructorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy HLV"));
        if (req.version() != null && !Objects.equals(req.version(), i.getVersion())) {
            throw new BusinessException("Thông tin HLV đã bị cập nhật đồng thời. Vui lòng tải lại.", HttpStatus.CONFLICT);
        }
        applyInstructor(i, req);
        i = instructorRepository.saveAndFlush(i);
        auditLogService.record(actor, "UPDATE_INSTRUCTOR", "INSTRUCTOR", i.getId(), "Cập nhật HLV " + i.getFullName());
        return i;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.YogaClassDto> listAllClasses() {
        return yogaClassRepository.findAll().stream().map(CatalogDtos.YogaClassDto::from).toList();
    }

    @Transactional
    public CatalogDtos.YogaClassDto createClass(AuthPrincipal actor, CatalogDtos.YogaClassRequest req) {
        if (yogaClassRepository.findByCodeIgnoreCase(req.code().trim()).isPresent()) {
            throw new BusinessException("Mã lớp học đã tồn tại", HttpStatus.CONFLICT);
        }
        YogaClass c = new YogaClass();
        applyYogaClass(c, req);
        c = yogaClassRepository.save(c);
        auditLogService.record(actor, "CREATE_YOGA_CLASS", "YOGA_CLASS", c.getId(), "Tạo lớp " + c.getName() + " (" + c.getPublishStatus() + ")");
        return CatalogDtos.YogaClassDto.from(c);
    }

    @Transactional
    public CatalogDtos.YogaClassDto updateClass(AuthPrincipal actor, Long id, CatalogDtos.YogaClassRequest req) {
        YogaClass c = yogaClassRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        if (req.version() != null && !Objects.equals(req.version(), c.getVersion())) {
            throw new BusinessException("Thông tin lớp học đã bị người khác cập nhật đồng thời. Vui lòng tải lại.", HttpStatus.CONFLICT);
        }
        applyYogaClass(c, req);
        c = yogaClassRepository.saveAndFlush(c);
        auditLogService.record(actor, "UPDATE_YOGA_CLASS", "YOGA_CLASS", c.getId(), "Cập nhật lớp " + c.getName() + " (" + c.getPublishStatus() + ")");
        return CatalogDtos.YogaClassDto.from(c);
    }

    @Transactional
    public void closeClassEnrollment(AuthPrincipal actor, Long id) {
        YogaClass c = yogaClassRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        c.setPublishStatus("CLOSED_ENROLLMENT");
        yogaClassRepository.save(c);
        auditLogService.record(actor, "CLOSE_CLASS_ENROLLMENT", "YOGA_CLASS", c.getId(), "Ngừng tuyển sinh lớp " + c.getName());
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.ScheduleDto> listAllSchedules() {
        return scheduleRepository.findAll().stream().map(CatalogDtos.ScheduleDto::from).toList();
    }

    @Transactional
    public CatalogDtos.ScheduleDto createSchedule(AuthPrincipal actor, CatalogDtos.ScheduleRequest req) {
        ClassSchedule s = new ClassSchedule();
        applySchedule(s, req);
        s = scheduleRepository.save(s);
        auditLogService.record(actor, "CREATE_SCHEDULE", "CLASS_SCHEDULE", s.getId(), "Tạo lịch tập ngày " + s.getScheduleDate());
        return CatalogDtos.ScheduleDto.from(s);
    }

    @Transactional
    public CatalogDtos.ScheduleDto updateSchedule(AuthPrincipal actor, Long id, CatalogDtos.ScheduleRequest req) {
        ClassSchedule s = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch tập"));
        if (req.version() != null && !Objects.equals(req.version(), s.getVersion())) {
            throw new BusinessException("Lịch tập đã bị người khác cập nhật đồng thời. Vui lòng tải lại.", HttpStatus.CONFLICT);
        }
        applySchedule(s, req);
        s = scheduleRepository.saveAndFlush(s);
        auditLogService.record(actor, "UPDATE_SCHEDULE", "CLASS_SCHEDULE", s.getId(), "Cập nhật lịch tập #" + s.getId());
        return CatalogDtos.ScheduleDto.from(s);
    }

    @Transactional
    public void cancelSchedule(AuthPrincipal actor, Long id) {
        ClassSchedule s = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch tập"));
        s.setStatus("CANCELLED");
        scheduleRepository.save(s);
        auditLogService.record(actor, "CANCEL_SCHEDULE", "CLASS_SCHEDULE", s.getId(), "Hủy lịch tập #" + s.getId());
    }

    @Transactional(readOnly = true)
    public List<Promotion> listAllPromotions() { return promotionRepository.findAll(); }

    @Transactional
    public Promotion createPromotion(AuthPrincipal actor, CatalogDtos.PromotionRequest req) {
        if (promotionRepository.findByCodeIgnoreCase(req.code().trim()).isPresent()) {
            throw new BusinessException("Mã khuyến mãi đã tồn tại", HttpStatus.CONFLICT);
        }
        Promotion p = new Promotion();
        applyPromotion(p, req);
        p = promotionRepository.save(p);
        auditLogService.record(actor, "CREATE_PROMOTION", "PROMOTION", p.getId(), "Tạo mã khuyến mãi " + p.getCode());
        return p;
    }

    @Transactional
    public Promotion updatePromotion(AuthPrincipal actor, Long id, CatalogDtos.PromotionRequest req) {
        Promotion p = promotionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chương trình khuyến mãi"));
        applyPromotion(p, req);
        p = promotionRepository.save(p);
        auditLogService.record(actor, "UPDATE_PROMOTION", "PROMOTION", p.getId(), "Cập nhật mã khuyến mãi " + p.getCode());
        return p;
    }

    @Transactional
    public void deactivatePromotion(AuthPrincipal actor, Long id) {
        Promotion p = promotionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chương trình khuyến mãi"));
        p.setActive(false);
        promotionRepository.save(p);
        auditLogService.record(actor, "DEACTIVATE_PROMOTION", "PROMOTION", p.getId(), "Tạm ngưng mã khuyến mãi " + p.getCode());
    }

    private void applyInstructor(Instructor i, CatalogDtos.InstructorRequest req) {
        i.setFullName(req.fullName().trim());
        i.setTitle(req.title());
        i.setLevel(req.level() != null ? req.level().trim().toUpperCase() : "CERTIFIED_INSTRUCTOR");
        i.setSpecialty(req.specialty().trim());
        i.setExperienceYears(req.experienceYears() != null ? req.experienceYears() : 1);
        i.setBio(req.bio());
        i.setAvatarUrl(req.avatarUrl());
        if (req.active() != null) i.setActive(req.active());
    }

    private void applyYogaClass(YogaClass c, CatalogDtos.YogaClassRequest req) {
        c.setCode(req.code().trim().toUpperCase());
        c.setName(req.name().trim());
        c.setCategory(req.category().trim().toUpperCase());
        c.setLevel(req.level().trim().toUpperCase());
        c.setTargetAudience(req.targetAudience());
        c.setLearningFormat(req.learningFormat() != null ? req.learningFormat().trim().toUpperCase() : "OFFLINE");
        c.setDurationMinutes(req.durationMinutes() != null ? req.durationMinutes() : 60);
        c.setFee(req.fee());
        c.setContactForPrice(req.contactForPrice() != null ? req.contactForPrice() : (req.fee() == null));
        c.setDescription(req.description());
        c.setContent(req.content());
        if (req.instructorId() != null) {
            c.setInstructor(instructorRepository.findById(req.instructorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy HLV")));
        }
        String st = req.publishStatus() != null && !req.publishStatus().isBlank()
                ? req.publishStatus().trim().toUpperCase() : "DRAFT";
        if (!List.of("DRAFT", "PUBLISHED", "CLOSED_ENROLLMENT").contains(st)) {
            throw new BusinessException("Trạng thái lớp không hợp lệ (DRAFT/PUBLISHED/CLOSED_ENROLLMENT)");
        }
        c.setPublishStatus(st);
    }

    private void applySchedule(ClassSchedule s, CatalogDtos.ScheduleRequest req) {
        YogaClass yc = yogaClassRepository.findById(req.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        s.setYogaClass(yc);
        if (req.instructorId() != null) {
            s.setInstructor(instructorRepository.findById(req.instructorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy HLV")));
        } else {
            s.setInstructor(yc.getInstructor());
        }
        s.setScheduleDate(req.scheduleDate());
        s.setStartTime(req.startTime());
        s.setEndTime(req.endTime());
        s.setLocation(req.location().trim());
        s.setLearningFormat(req.learningFormat() != null ? req.learningFormat().trim().toUpperCase() : "OFFLINE");
        s.setCapacity(req.capacity() != null ? req.capacity() : 20);
        if (req.enrolledCount() != null) s.setEnrolledCount(req.enrolledCount());
        s.setStatus(req.status() != null && !req.status().isBlank() ? req.status().trim().toUpperCase() : "OPEN");
        s.setNote(req.note());
    }

    private void applyPromotion(Promotion p, CatalogDtos.PromotionRequest req) {
        p.setCode(req.code().trim().toUpperCase());
        p.setTitle(req.title().trim());
        p.setDescription(req.description());
        p.setDiscountType(req.discountType() != null ? req.discountType().trim().toUpperCase() : "PERCENT");
        p.setDiscountValue(req.discountValue());
        p.setMinOrderAmount(req.minOrderAmount() != null ? req.minOrderAmount() : java.math.BigDecimal.ZERO);
        p.setMaxUses(req.maxUses());
        p.setApplicableCourseId(req.applicableCourseId());
        p.setValidFrom(req.validFrom());
        p.setValidUntil(req.validUntil());
        if (req.active() != null) p.setActive(req.active());
    }
}

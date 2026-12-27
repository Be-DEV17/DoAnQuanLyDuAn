package com.yogastudio.modules.catalog;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.PageResponse;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.Role;
import com.yogastudio.modules.auth.RoleRepository;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.notifications.EmailService;
import com.yogastudio.modules.notifications.NotificationService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
public class CatalogService {

    private final InstructorRepository instructorRepository;
    private final YogaClassRepository yogaClassRepository;
    private final ClassScheduleRepository scheduleRepository;
    private final ClassRegistrationRepository registrationRepository;
    private final PromotionRepository promotionRepository;
    private final PromotionService promotionService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final AuditLogService auditLogService;

    public CatalogService(InstructorRepository instructorRepository,
                          YogaClassRepository yogaClassRepository,
                          ClassScheduleRepository scheduleRepository,
                          ClassRegistrationRepository registrationRepository,
                          PromotionRepository promotionRepository,
                          PromotionService promotionService,
                          UserRepository userRepository,
                          RoleRepository roleRepository,
                          PasswordEncoder passwordEncoder,
                          NotificationService notificationService,
                          EmailService emailService,
                          AuditLogService auditLogService) {
        this.instructorRepository = instructorRepository;
        this.yogaClassRepository = yogaClassRepository;
        this.scheduleRepository = scheduleRepository;
        this.registrationRepository = registrationRepository;
        this.promotionRepository = promotionRepository;
        this.promotionService = promotionService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
        this.emailService = emailService;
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

    // ===== Real Direct Class Schedule Registrations & Online Payment =====

    @Transactional
    public CatalogDtos.ClassRegistrationDto registerForSchedule(Long userId, Long scheduleId, CatalogDtos.RegisterScheduleRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản học viên"));
        ClassSchedule schedule = scheduleRepository.findByIdForUpdate(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch tập"));
        YogaClass yogaClass = schedule.getYogaClass();

        if (!"PUBLISHED".equalsIgnoreCase(yogaClass.getPublishStatus())) {
            throw new BusinessException("Lớp học này hiện đã ngừng tuyển sinh");
        }
        if ("CANCELLED".equalsIgnoreCase(schedule.getStatus()) || "EXPIRED".equalsIgnoreCase(schedule.getStatus())
                || schedule.getScheduleDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Lịch tập này đã hết hạn hoặc bị hủy");
        }

        var existingOpt = registrationRepository.findByScheduleIdAndUserId(scheduleId, userId);
        if (existingOpt.isPresent() && "REGISTERED".equalsIgnoreCase(existingOpt.get().getStatus())) {
            throw new BusinessException("Bạn đã đăng ký tham gia lịch lớp này rồi", HttpStatus.CONFLICT);
        }

        int currentRealCount = (int) registrationRepository.countByScheduleIdAndStatus(scheduleId, "REGISTERED");
        if (currentRealCount >= schedule.getCapacity()) {
            schedule.setEnrolledCount(currentRealCount);
            schedule.setStatus("FULL");
            scheduleRepository.save(schedule);
            throw new BusinessException("Lịch lớp này đã đủ sĩ số tối đa", HttpStatus.CONFLICT);
        }

        boolean contactPrice = Boolean.TRUE.equals(yogaClass.getContactForPrice()) || yogaClass.getFee() == null;
        BigDecimal baseAmount = contactPrice ? BigDecimal.ZERO : yogaClass.getFee();
        String promoCode = req != null ? req.promotionCode() : null;
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal finalAmount = baseAmount;
        String appliedPromo = null;
        if (!contactPrice && promoCode != null && !promoCode.isBlank()) {
            PromotionService.DiscountResult disc = promotionService.applyPromotion(promoCode, baseAmount, null);
            discountAmount = disc.discountAmount();
            finalAmount = disc.finalAmount();
            appliedPromo = disc.code();
        }

        String method = (req != null && req.paymentMethod() != null && !req.paymentMethod().isBlank())
                ? req.paymentMethod().trim().toUpperCase()
                : (contactPrice ? "CONTACT" : "ONLINE_GATEWAY");

        ClassRegistration reg = existingOpt.orElseGet(ClassRegistration::new);
        reg.setSchedule(schedule);
        reg.setClassId(yogaClass.getId());
        reg.setUser(user);
        reg.setStatus("REGISTERED");
        reg.setSourceChannel("WEB");
        reg.setReminderSentAt(null);
        reg.setOrderCode("CLS-ORD-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        reg.setTransactionRef("CLS-TX-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase());
        reg.setAmount(baseAmount);
        reg.setDiscountAmount(discountAmount);
        reg.setFinalAmount(finalAmount);
        reg.setPromotionCode(appliedPromo);
        reg.setPaymentMethod(method);
        reg.setProofNote(null);
        reg.setPaidAt(null);
        if (contactPrice || finalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            reg.setPaymentStatus("FREE_OR_CONTACT");
        } else if ("BANK_TRANSFER".equals(method) || "CASH".equals(method)) {
            reg.setPaymentStatus("PENDING_VERIFICATION");
        } else {
            reg.setPaymentStatus("PENDING");
        }
        reg = registrationRepository.save(reg);

        schedule = syncScheduleSlotCount(schedule);
        reg.setSchedule(schedule);

        notificationService.notify(userId, "CLASS_REGISTERED",
                "Đăng ký tham gia lớp thành công",
                "Bạn đã đăng ký lớp '" + yogaClass.getName() + "' ngày " + schedule.getScheduleDate()
                        + " (Mã đơn: " + reg.getOrderCode() + ").");
        sendRegistrationEmail(user, schedule, reg, "CLASS_REGISTERED",
                "[ZenflowYOGA] Xác nhận đăng ký lớp " + yogaClass.getName(),
                "Xin chào " + user.getFullName() + ",\n\n"
                        + "Bạn đã đăng ký thành công lớp " + yogaClass.getName() + ".\n"
                        + "- Thời gian: " + schedule.getScheduleDate() + " (" + schedule.getStartTime() + " - " + schedule.getEndTime() + ")\n"
                        + "- Địa điểm: " + schedule.getLocation() + "\n"
                        + "- Mã đăng ký: " + reg.getOrderCode() + "\n"
                        + "- Trạng thái thanh toán: " + reg.getPaymentStatus() + "\n\n"
                        + "Hẹn gặp bạn tại phòng tập ZenflowYOGA!");

        return CatalogDtos.ClassRegistrationDto.from(reg);
    }

    @Transactional
    public CatalogDtos.ClassRegistrationDto payClassRegistration(Long userId, Long scheduleId, CatalogDtos.PayScheduleRequest req) {
        ClassRegistration reg = registrationRepository.findByScheduleIdAndUserId(scheduleId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa đăng ký lịch lớp này"));
        if (!"REGISTERED".equalsIgnoreCase(reg.getStatus())) {
            throw new BusinessException("Đăng ký lớp này đã bị hủy, không thể thanh toán");
        }
        if ("PAID".equalsIgnoreCase(reg.getPaymentStatus())) {
            throw new BusinessException("Gói lớp này đã được thanh toán trước đó", HttpStatus.CONFLICT);
        }

        String method = (req != null && req.paymentMethod() != null && !req.paymentMethod().isBlank())
                ? req.paymentMethod().trim().toUpperCase()
                : (reg.getPaymentMethod() != null ? reg.getPaymentMethod() : "ONLINE_GATEWAY");
        if (!List.of("ONLINE_GATEWAY", "BANK_TRANSFER", "CASH").contains(method)) {
            throw new BusinessException("Phương thức thanh toán không hợp lệ (ONLINE_GATEWAY / BANK_TRANSFER / CASH)");
        }

        reg.setPaymentMethod(method);
        if ("ONLINE_GATEWAY".equals(method)) {
            reg.setPaymentStatus("PAID");
            reg.setPaidAt(LocalDateTime.now());
            reg.setProofNote("Đã thanh toán trực tuyến qua cổng HMAC (" + reg.getTransactionRef() + ")");
            notificationService.notify(userId, "CLASS_PAID",
                    "Thanh toán gói lớp thành công",
                    "Đã xác nhận thanh toán " + reg.getFinalAmount().stripTrailingZeros().toPlainString()
                            + " VND cho lớp '" + reg.getSchedule().getYogaClass().getName() + "'.");
        } else if ("BANK_TRANSFER".equals(method)) {
            reg.setPaymentStatus("PENDING_VERIFICATION");
            if (req != null && req.proofNote() != null && !req.proofNote().isBlank()) {
                reg.setProofNote(req.proofNote().trim());
            }
        } else {
            reg.setPaymentStatus("PENDING_VERIFICATION");
            reg.setProofNote("Đăng ký thanh toán tiền mặt tại quầy lễ tân (" + reg.getOrderCode() + ")");
        }

        reg = registrationRepository.save(reg);
        return CatalogDtos.ClassRegistrationDto.from(reg);
    }

    @Transactional
    public CatalogDtos.ClassRegistrationDto cancelScheduleRegistration(Long userId, Long scheduleId) {
        ClassSchedule schedule = scheduleRepository.findByIdForUpdate(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch tập"));
        ClassRegistration reg = registrationRepository.findByScheduleIdAndUserId(scheduleId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa đăng ký lịch lớp này"));
        if (!"REGISTERED".equalsIgnoreCase(reg.getStatus())) {
            throw new BusinessException("Đăng ký lớp này đã được hủy trước đó");
        }
        reg.setStatus("CANCELLED");
        if (!"PAID".equalsIgnoreCase(reg.getPaymentStatus())) {
            reg.setPaymentStatus("CANCELLED");
        }
        reg = registrationRepository.save(reg);

        schedule = syncScheduleSlotCount(schedule);
        reg.setSchedule(schedule);

        sendRegistrationEmail(reg.getUser(), schedule, reg, "CLASS_CANCELLED",
                "[ZenflowYOGA] Xác nhận hủy đăng ký lớp " + schedule.getYogaClass().getName(),
                "Xin chào " + reg.getUser().getFullName() + ",\n\n"
                        + "Yêu cầu hủy đăng ký lớp " + schedule.getYogaClass().getName()
                        + " ngày " + schedule.getScheduleDate() + " đã được ghi nhận.\n"
                        + "Chỗ trống của lớp đã được cập nhật tự động trên hệ thống ZenflowYOGA.");

        return CatalogDtos.ClassRegistrationDto.from(reg);
    }

    // ===== Centralized Staff Registrations (Omnichannel Booking, Confirm, Switch, Cancel) =====

    @Transactional(readOnly = true)
    public List<CatalogDtos.AdminClassRegistrationDto> listAdminRegistrations(
            Long classId, Long scheduleId, Long instructorId, String status,
            String paymentStatus, String channel, String keyword,
            LocalDate fromDate, LocalDate toDate) {
        String kw = keyword != null ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        return registrationRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> classId == null || Objects.equals(r.getClassId(), classId))
                .filter(r -> scheduleId == null || Objects.equals(r.getSchedule().getId(), scheduleId))
                .filter(r -> instructorId == null || (r.getSchedule().getInstructor() != null
                        && Objects.equals(r.getSchedule().getInstructor().getId(), instructorId)))
                .filter(r -> status == null || status.isBlank() || status.equalsIgnoreCase(r.getStatus()))
                .filter(r -> paymentStatus == null || paymentStatus.isBlank() || paymentStatus.equalsIgnoreCase(r.getPaymentStatus()))
                .filter(r -> channel == null || channel.isBlank() || channel.equalsIgnoreCase(r.getSourceChannel()))
                .filter(r -> fromDate == null || !r.getSchedule().getScheduleDate().isBefore(fromDate))
                .filter(r -> toDate == null || !r.getSchedule().getScheduleDate().isAfter(toDate))
                .filter(r -> kw == null || kw.isBlank()
                        || (r.getUser().getFullName() != null && r.getUser().getFullName().toLowerCase(Locale.ROOT).contains(kw))
                        || (r.getUser().getEmail() != null && r.getUser().getEmail().toLowerCase(Locale.ROOT).contains(kw))
                        || (r.getUser().getPhone() != null && r.getUser().getPhone().contains(kw))
                        || (r.getOrderCode() != null && r.getOrderCode().toLowerCase(Locale.ROOT).contains(kw))
                        || r.getSchedule().getYogaClass().getName().toLowerCase(Locale.ROOT).contains(kw))
                .map(CatalogDtos.AdminClassRegistrationDto::from)
                .toList();
    }

    @Transactional
    public CatalogDtos.AdminClassRegistrationDto staffCreateRegistration(
            AuthPrincipal actor, CatalogDtos.StaffCreateRegistrationRequest req) {
        ClassSchedule schedule = scheduleRepository.findByIdForUpdate(req.scheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch tập"));
        YogaClass yogaClass = schedule.getYogaClass();

        if (!"PUBLISHED".equalsIgnoreCase(yogaClass.getPublishStatus())) {
            throw new BusinessException("Lớp học này hiện đã ngừng tuyển sinh");
        }
        if ("CANCELLED".equalsIgnoreCase(schedule.getStatus()) || "EXPIRED".equalsIgnoreCase(schedule.getStatus())
                || schedule.getScheduleDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Lịch tập này đã hết hạn hoặc bị hủy");
        }

        User member = resolveOrCreateMember(req);

        var existingOpt = registrationRepository.findByScheduleIdAndUserId(schedule.getId(), member.getId());
        if (existingOpt.isPresent() && "REGISTERED".equalsIgnoreCase(existingOpt.get().getStatus())) {
            throw new BusinessException("Hội viên này đã đăng ký lịch lớp này rồi", HttpStatus.CONFLICT);
        }

        int currentRealCount = (int) registrationRepository.countByScheduleIdAndStatus(schedule.getId(), "REGISTERED");
        if (currentRealCount >= schedule.getCapacity()) {
            schedule.setEnrolledCount(currentRealCount);
            schedule.setStatus("FULL");
            scheduleRepository.save(schedule);
            throw new BusinessException("Lịch lớp này đã đủ sĩ số tối đa", HttpStatus.CONFLICT);
        }

        boolean contactPrice = Boolean.TRUE.equals(yogaClass.getContactForPrice()) || yogaClass.getFee() == null;
        BigDecimal baseAmount = contactPrice ? BigDecimal.ZERO : yogaClass.getFee();
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal finalAmount = baseAmount;
        String appliedPromo = null;
        if (!contactPrice && req.promotionCode() != null && !req.promotionCode().isBlank()) {
            PromotionService.DiscountResult disc = promotionService.applyPromotion(req.promotionCode(), baseAmount, null);
            discountAmount = disc.discountAmount();
            finalAmount = disc.finalAmount();
            appliedPromo = disc.code();
        }

        String channel = (req.sourceChannel() != null && !req.sourceChannel().isBlank())
                ? req.sourceChannel().trim().toUpperCase(Locale.ROOT)
                : "COUNTER";
        String method = (req.paymentMethod() != null && !req.paymentMethod().isBlank())
                ? req.paymentMethod().trim().toUpperCase(Locale.ROOT)
                : (contactPrice ? "CONTACT" : "CASH");

        ClassRegistration reg = existingOpt.orElseGet(ClassRegistration::new);
        reg.setSchedule(schedule);
        reg.setClassId(yogaClass.getId());
        reg.setUser(member);
        reg.setStatus("REGISTERED");
        reg.setSourceChannel(channel);
        reg.setChatSessionId(req.chatSessionId());
        reg.setRegisteredByUserId(actor.getId());
        reg.setReminderSentAt(null);
        reg.setNote(req.note());
        reg.setOrderCode("CLS-ORD-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        reg.setTransactionRef("CLS-TX-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase());
        reg.setAmount(baseAmount);
        reg.setDiscountAmount(discountAmount);
        reg.setFinalAmount(finalAmount);
        reg.setPromotionCode(appliedPromo);
        reg.setPaymentMethod(method);
        if (contactPrice || finalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            reg.setPaymentStatus("FREE_OR_CONTACT");
            reg.setPaidAt(null);
        } else if (Boolean.TRUE.equals(req.markPaid())) {
            reg.setPaymentStatus("PAID");
            reg.setPaidAt(LocalDateTime.now());
            reg.setProofNote("Nhân viên " + actor.getFullName() + " xác nhận thu học phí (" + method + ")");
        } else {
            reg.setPaymentStatus("PENDING_VERIFICATION");
            reg.setPaidAt(null);
        }
        reg = registrationRepository.save(reg);

        schedule = syncScheduleSlotCount(schedule);
        reg.setSchedule(schedule);

        auditLogService.record(actor, "STAFF_REGISTER_CLASS", "CLASS_REGISTRATION", reg.getId(),
                "Đăng ký lớp #" + yogaClass.getCode() + " cho " + member.getEmail() + " từ kênh " + channel);
        notificationService.notify(member.getId(), "CLASS_REGISTERED",
                "Đã giữ chỗ lớp học thành công",
                "Nhân viên ZenflowYOGA đã đăng ký lớp '" + yogaClass.getName() + "' ngày "
                        + schedule.getScheduleDate() + " (" + schedule.getStartTime() + ") cho bạn.");
        sendRegistrationEmail(member, schedule, reg, "CLASS_REGISTERED",
                "[ZenflowYOGA] Thông báo đăng ký lớp " + yogaClass.getName(),
                "Xin chào " + member.getFullName() + ",\n\n"
                        + "Nhân viên ZenflowYOGA đã hoàn tất giữ chỗ lớp " + yogaClass.getName() + " cho bạn.\n"
                        + "- Kênh tiếp nhận: " + channel + "\n"
                        + "- Lịch học: " + schedule.getScheduleDate() + " (" + schedule.getStartTime() + " - " + schedule.getEndTime() + ")\n"
                        + "- Địa điểm: " + schedule.getLocation() + "\n"
                        + "- Mã đăng ký: " + reg.getOrderCode() + "\n"
                        + "- Trạng thái thanh toán: " + reg.getPaymentStatus());

        return CatalogDtos.AdminClassRegistrationDto.from(reg);
    }

    @Transactional
    public CatalogDtos.AdminClassRegistrationDto staffConfirmRegistration(
            AuthPrincipal actor, Long registrationId, CatalogDtos.StaffConfirmRegistrationRequest req) {
        ClassRegistration reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt đăng ký"));
        if (!"REGISTERED".equalsIgnoreCase(reg.getStatus())) {
            throw new BusinessException("Chỉ có thể xác nhận lượt đăng ký đang hoạt động");
        }
        if (req != null && req.paymentMethod() != null && !req.paymentMethod().isBlank()) {
            reg.setPaymentMethod(req.paymentMethod().trim().toUpperCase(Locale.ROOT));
        }
        reg.setPaymentStatus("PAID");
        reg.setPaidAt(LocalDateTime.now());
        if (req != null && req.note() != null && !req.note().isBlank()) {
            reg.setNote(req.note().trim());
        }
        reg = registrationRepository.save(reg);

        auditLogService.record(actor, "STAFF_CONFIRM_REGISTRATION", "CLASS_REGISTRATION", reg.getId(),
                "Xác nhận thanh toán/tham gia đăng ký #" + reg.getOrderCode());
        notificationService.notify(reg.getUser().getId(), "CLASS_CONFIRMED",
                "Đã xác nhận đăng ký lớp",
                "Đăng ký lớp '" + reg.getSchedule().getYogaClass().getName() + "' ngày "
                        + reg.getSchedule().getScheduleDate() + " đã được xác nhận hoàn tất.");
        sendRegistrationEmail(reg.getUser(), reg.getSchedule(), reg, "CLASS_CONFIRMED",
                "[ZenflowYOGA] Xác nhận hoàn tất đăng ký lớp " + reg.getSchedule().getYogaClass().getName(),
                "Xin chào " + reg.getUser().getFullName() + ",\n\n"
                        + "Đăng ký lớp " + reg.getSchedule().getYogaClass().getName() + " (Mã: " + reg.getOrderCode()
                        + ") đã được xác nhận thanh toán.\n"
                        + "- Thời gian: " + reg.getSchedule().getScheduleDate() + " (" + reg.getSchedule().getStartTime() + " - " + reg.getSchedule().getEndTime() + ")\n"
                        + "- Địa điểm: " + reg.getSchedule().getLocation());

        return CatalogDtos.AdminClassRegistrationDto.from(reg);
    }

    @Transactional
    public CatalogDtos.AdminClassRegistrationDto staffCancelRegistration(
            AuthPrincipal actor, Long registrationId, CatalogDtos.StaffCancelRegistrationRequest req) {
        ClassRegistration reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt đăng ký"));
        if (!"REGISTERED".equalsIgnoreCase(reg.getStatus())) {
            throw new BusinessException("Lượt đăng ký này đã được hủy trước đó");
        }
        ClassSchedule schedule = scheduleRepository.findByIdForUpdate(reg.getSchedule().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch tập"));

        reg.setStatus("CANCELLED");
        if (!"PAID".equalsIgnoreCase(reg.getPaymentStatus())) {
            reg.setPaymentStatus("CANCELLED");
        }
        String reason = req != null && req.reason() != null ? req.reason().trim() : "Hủy theo yêu cầu qua nhân viên";
        reg.setNote(reason);
        reg = registrationRepository.save(reg);

        schedule = syncScheduleSlotCount(schedule);
        reg.setSchedule(schedule);

        auditLogService.record(actor, "STAFF_CANCEL_REGISTRATION", "CLASS_REGISTRATION", reg.getId(),
                "Hủy đăng ký #" + reg.getOrderCode() + " | Lý do: " + reason);
        notificationService.notify(reg.getUser().getId(), "CLASS_CANCELLED",
                "Thông báo hủy đăng ký lớp",
                "Đăng ký lớp '" + schedule.getYogaClass().getName() + "' ngày " + schedule.getScheduleDate()
                        + " đã được hủy. Lý do: " + reason);
        sendRegistrationEmail(reg.getUser(), schedule, reg, "CLASS_CANCELLED",
                "[ZenflowYOGA] Thông báo hủy lịch lớp " + schedule.getYogaClass().getName(),
                "Xin chào " + reg.getUser().getFullName() + ",\n\n"
                        + "Đăng ký lớp " + schedule.getYogaClass().getName() + " ngày " + schedule.getScheduleDate()
                        + " đã được hủy theo yêu cầu.\n- Lý do: " + reason);

        return CatalogDtos.AdminClassRegistrationDto.from(reg);
    }

    @Transactional
    public CatalogDtos.AdminClassRegistrationDto staffSwitchSchedule(
            AuthPrincipal actor, Long registrationId, CatalogDtos.SwitchScheduleRequest req) {
        ClassRegistration reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt đăng ký"));
        if (!"REGISTERED".equalsIgnoreCase(reg.getStatus())) {
            throw new BusinessException("Chỉ có thể đổi lịch cho đăng ký đang hoạt động");
        }
        Long oldScheduleId = reg.getSchedule().getId();
        Long newScheduleId = req.targetScheduleId();
        if (Objects.equals(oldScheduleId, newScheduleId)) {
            throw new BusinessException("Lịch mới trùng với lịch hiện tại");
        }

        // Lock both schedules in deterministic ascending ID order to prevent deadlocks
        Long firstId = Math.min(oldScheduleId, newScheduleId);
        Long secondId = Math.max(oldScheduleId, newScheduleId);
        ClassSchedule first = scheduleRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch tập #" + firstId));
        ClassSchedule second = scheduleRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch tập #" + secondId));

        ClassSchedule oldSchedule = Objects.equals(first.getId(), oldScheduleId) ? first : second;
        ClassSchedule newSchedule = Objects.equals(first.getId(), newScheduleId) ? first : second;

        if ("CANCELLED".equalsIgnoreCase(newSchedule.getStatus()) || "EXPIRED".equalsIgnoreCase(newSchedule.getStatus())
                || newSchedule.getScheduleDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Lịch tập muốn chuyển tới đã hết hạn hoặc bị hủy");
        }
        var duplicateOpt = registrationRepository.findByScheduleIdAndUserId(newScheduleId, reg.getUser().getId());
        if (duplicateOpt.isPresent() && "REGISTERED".equalsIgnoreCase(duplicateOpt.get().getStatus())) {
            throw new BusinessException("Hội viên đã có tên trong lịch tập mới này rồi", HttpStatus.CONFLICT);
        }
        if (duplicateOpt.isPresent() && !"REGISTERED".equalsIgnoreCase(duplicateOpt.get().getStatus())) {
            // Remove old cancelled record on target schedule to respect unique(schedule_id, user_id)
            registrationRepository.delete(duplicateOpt.get());
            registrationRepository.flush();
        }

        int newCount = (int) registrationRepository.countByScheduleIdAndStatus(newScheduleId, "REGISTERED");
        if (newCount >= newSchedule.getCapacity()) {
            newSchedule.setEnrolledCount(newCount);
            newSchedule.setStatus("FULL");
            scheduleRepository.save(newSchedule);
            throw new BusinessException("Lịch tập mới đã hết chỗ trống", HttpStatus.CONFLICT);
        }

        String oldLabel = oldSchedule.getYogaClass().getName() + " (" + oldSchedule.getScheduleDate() + " " + oldSchedule.getStartTime() + ")";
        reg.setSchedule(newSchedule);
        reg.setClassId(newSchedule.getYogaClass().getId());
        reg.setReminderSentAt(null);
        String reason = req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "Đổi lịch theo yêu cầu hội viên";
        reg.setNote("Đổi từ " + oldLabel + " | " + reason);
        reg = registrationRepository.saveAndFlush(reg);

        syncScheduleSlotCount(oldSchedule);
        newSchedule = syncScheduleSlotCount(newSchedule);
        reg.setSchedule(newSchedule);

        auditLogService.record(actor, "STAFF_SWITCH_SCHEDULE", "CLASS_REGISTRATION", reg.getId(),
                "Đổi lịch #" + reg.getOrderCode() + " từ #" + oldScheduleId + " sang #" + newScheduleId);
        notificationService.notify(reg.getUser().getId(), "CLASS_SWITCHED",
                "Đổi lịch học thành công",
                "Lịch học của bạn đã được chuyển sang '" + newSchedule.getYogaClass().getName()
                        + "' ngày " + newSchedule.getScheduleDate() + " lúc " + newSchedule.getStartTime() + ".");
        sendRegistrationEmail(reg.getUser(), newSchedule, reg, "CLASS_SWITCHED",
                "[ZenflowYOGA] Thông báo đổi lịch lớp " + newSchedule.getYogaClass().getName(),
                "Xin chào " + reg.getUser().getFullName() + ",\n\n"
                        + "Lịch học của bạn đã được chuyển thành công:\n"
                        + "- Lịch cũ: " + oldLabel + "\n"
                        + "- Lịch mới: " + newSchedule.getYogaClass().getName() + " (" + newSchedule.getScheduleDate()
                        + " " + newSchedule.getStartTime() + " - " + newSchedule.getEndTime() + ")\n"
                        + "- Địa điểm: " + newSchedule.getLocation() + "\n"
                        + "- Ghi chú: " + reason);

        return CatalogDtos.AdminClassRegistrationDto.from(reg);
    }

    private ClassSchedule syncScheduleSlotCount(ClassSchedule schedule) {
        int realCount = (int) registrationRepository.countByScheduleIdAndStatus(schedule.getId(), "REGISTERED");
        schedule.setEnrolledCount(realCount);
        if (!"CANCELLED".equalsIgnoreCase(schedule.getStatus()) && !"EXPIRED".equalsIgnoreCase(schedule.getStatus())) {
            schedule.setStatus(realCount >= schedule.getCapacity() ? "FULL" : "OPEN");
        }
        return scheduleRepository.save(schedule);
    }

    private User resolveOrCreateMember(CatalogDtos.StaffCreateRegistrationRequest req) {
        if (req.userId() != null) {
            return userRepository.findById(req.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản hội viên #" + req.userId()));
        }
        if (req.memberEmail() != null && !req.memberEmail().isBlank()) {
            var byEmail = userRepository.findByEmailIgnoreCase(req.memberEmail().trim());
            if (byEmail.isPresent()) return byEmail.get();
        }
        if (req.memberPhone() != null && !req.memberPhone().isBlank()) {
            var byPhone = userRepository.findFirstByPhone(req.memberPhone().trim());
            if (byPhone.isPresent()) return byPhone.get();
        }
        if ((req.memberEmail() == null || req.memberEmail().isBlank())
                && (req.memberPhone() == null || req.memberPhone().isBlank())) {
            throw new BusinessException("Vui lòng chọn hội viên hoặc cung cấp Email / Số điện thoại");
        }
        String email = (req.memberEmail() != null && !req.memberEmail().isBlank())
                ? req.memberEmail().trim().toLowerCase(Locale.ROOT)
                : ("hv." + req.memberPhone().replaceAll("\\D", "") + "@zenflow.vn");
        Role studentRole = roleRepository.findByCodeIgnoreCase("STUDENT")
                .orElseThrow(() -> new BusinessException("Không tìm thấy vai trò STUDENT"));
        User created = new User();
        created.setFullName(req.memberFullName() != null && !req.memberFullName().isBlank()
                ? req.memberFullName().trim() : "Hội viên mới");
        created.setEmail(email);
        created.setPhone(req.memberPhone() != null ? req.memberPhone().trim() : null);
        created.setPasswordHash(passwordEncoder.encode("Yoga@123"));
        created.setRole(studentRole);
        created.setStatus("ACTIVE");
        return userRepository.save(created);
    }

    private void sendRegistrationEmail(User user, ClassSchedule schedule, ClassRegistration reg,
                                       String emailType, String subject, String body) {
        if (user == null || user.getEmail() == null || user.getEmail().isBlank()) return;
        emailService.sendEmail(user.getEmail(), subject, body, emailType);
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.ClassRegistrationDto> listMyRegisteredSchedules(Long userId) {
        return registrationRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, "REGISTERED").stream()
                .map(CatalogDtos.ClassRegistrationDto::from)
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

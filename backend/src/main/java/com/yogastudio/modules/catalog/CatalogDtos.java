package com.yogastudio.modules.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public class CatalogDtos {

    public record YogaClassDto(
            Long id, String code, String name, String category, String level,
            String targetAudience, String learningFormat, Integer durationMinutes,
            BigDecimal fee, boolean contactForPrice, String priceDisplay,
            String description, String content, String publishStatus, boolean acceptingEnrollment,
            Long instructorId, String instructorName, Long version
    ) {
        public static YogaClassDto from(YogaClass c) {
            boolean contactPrice = Boolean.TRUE.equals(c.getContactForPrice()) || c.getFee() == null;
            String display = contactPrice ? "Liên hệ" : c.getFee().stripTrailingZeros().toPlainString() + " VND";
            boolean accepting = "PUBLISHED".equalsIgnoreCase(c.getPublishStatus());
            return new YogaClassDto(
                    c.getId(), c.getCode(), c.getName(), c.getCategory(), c.getLevel(),
                    c.getTargetAudience(), c.getLearningFormat(), c.getDurationMinutes(),
                    contactPrice ? null : c.getFee(), contactPrice, display,
                    c.getDescription(), c.getContent(), c.getPublishStatus(), accepting,
                    c.getInstructor() != null ? c.getInstructor().getId() : null,
                    c.getInstructor() != null ? c.getInstructor().getFullName() : null,
                    c.getVersion()
            );
        }
    }

    public record ScheduleDto(
            Long id, Long classId, String classCode, String className, String category, String level,
            Long instructorId, String instructorName, LocalDate scheduleDate,
            LocalTime startTime, LocalTime endTime, String location, String learningFormat,
            Integer capacity, Integer enrolledCount, int availableSlots,
            String status, String note, Long version
    ) {
        public static ScheduleDto from(ClassSchedule s) {
            String effectiveStatus = s.getStatus();
            if ("OPEN".equalsIgnoreCase(effectiveStatus) && s.getScheduleDate().isBefore(LocalDate.now())) {
                effectiveStatus = "EXPIRED";
            } else if ("OPEN".equalsIgnoreCase(effectiveStatus) && s.getAvailableSlots() <= 0) {
                effectiveStatus = "FULL";
            }
            return new ScheduleDto(
                    s.getId(),
                    s.getYogaClass().getId(), s.getYogaClass().getCode(), s.getYogaClass().getName(),
                    s.getYogaClass().getCategory(), s.getYogaClass().getLevel(),
                    s.getInstructor() != null ? s.getInstructor().getId() : null,
                    s.getInstructor() != null ? s.getInstructor().getFullName() : null,
                    s.getScheduleDate(), s.getStartTime(), s.getEndTime(),
                    s.getLocation(), s.getLearningFormat(),
                    s.getCapacity(), s.getEnrolledCount(), s.getAvailableSlots(),
                    effectiveStatus, s.getNote(), s.getVersion()
            );
        }
    }

    public record InstructorRequest(
            @NotBlank(message = "Tên HLV không được để trống") String fullName,
            String title,
            String level,
            @NotBlank(message = "Chuyên môn không được để trống") String specialty,
            Integer experienceYears,
            String bio,
            String avatarUrl,
            Boolean active,
            Long version
    ) {}

    public record YogaClassRequest(
            @NotBlank(message = "Mã lớp không được để trống") String code,
            @NotBlank(message = "Tên lớp không được để trống") String name,
            @NotBlank(message = "Danh mục không được để trống") String category,
            @NotBlank(message = "Trình độ không được để trống") String level,
            String targetAudience,
            String learningFormat,
            Integer durationMinutes,
            BigDecimal fee,
            Boolean contactForPrice,
            String description,
            String content,
            Long instructorId,
            String publishStatus,
            Long version
    ) {}

    public record ScheduleRequest(
            @NotNull(message = "classId không được để trống") Long classId,
            Long instructorId,
            @NotNull(message = "Ngày học không được để trống") LocalDate scheduleDate,
            @NotNull(message = "Giờ bắt đầu không được để trống") LocalTime startTime,
            @NotNull(message = "Giờ kết thúc không được để trống") LocalTime endTime,
            @NotBlank(message = "Địa điểm không được để trống") String location,
            String learningFormat,
            Integer capacity,
            Integer enrolledCount,
            String status,
            String note,
            Long version
    ) {}

    public record PromotionRequest(
            @NotBlank(message = "Mã khuyến mãi không được để trống") String code,
            @NotBlank(message = "Tiêu đề khuyến mãi không được để trống") String title,
            String description,
            String discountType,
            @NotNull(message = "Giá trị giảm không được để trống") BigDecimal discountValue,
            BigDecimal minOrderAmount,
            Integer maxUses,
            Long applicableCourseId,
            @NotNull(message = "Ngày bắt đầu không được để trống") LocalDate validFrom,
            @NotNull(message = "Ngày kết thúc không được để trống") LocalDate validUntil,
            Boolean active
    ) {}

    public record RegisterScheduleRequest(
            String promotionCode,
            String paymentMethod
    ) {}

    public record PayScheduleRequest(
            String paymentMethod,
            String proofNote
    ) {}

    public record StaffCreateRegistrationRequest(
            @NotNull(message = "Lịch học không được để trống") Long scheduleId,
            Long userId,
            String memberFullName,
            String memberEmail,
            String memberPhone,
            String sourceChannel,
            Long chatSessionId,
            String paymentMethod,
            Boolean markPaid,
            String promotionCode,
            String note
    ) {}

    public record StaffConfirmRegistrationRequest(
            String paymentMethod,
            String note
    ) {}

    public record SwitchScheduleRequest(
            @NotNull(message = "Lịch học mới không được để trống") Long targetScheduleId,
            String reason
    ) {}

    public record StaffCancelRegistrationRequest(
            String reason
    ) {}

    public record AdminClassRegistrationDto(
            Long id, Long scheduleId, Long classId, String classCode, String className,
            Long instructorId, String instructorName,
            LocalDate scheduleDate, LocalTime startTime, LocalTime endTime,
            String location, Integer capacity, Integer enrolledCount, int availableSlots,
            String scheduleStatus,
            Long userId, String memberName, String memberEmail, String memberPhone,
            String status, String sourceChannel, Long chatSessionId, Long registeredByUserId,
            String orderCode, BigDecimal finalAmount, String paymentMethod, String paymentStatus,
            String note, java.time.LocalDateTime reminderSentAt, java.time.LocalDateTime createdAt
    ) {
        public static AdminClassRegistrationDto from(ClassRegistration r) {
            ScheduleDto s = ScheduleDto.from(r.getSchedule());
            return new AdminClassRegistrationDto(
                    r.getId(), s.id(), s.classId(), s.classCode(), s.className(),
                    s.instructorId(), s.instructorName(),
                    s.scheduleDate(), s.startTime(), s.endTime(),
                    s.location(), s.capacity(), s.enrolledCount(), s.availableSlots(),
                    s.status(),
                    r.getUser().getId(), r.getUser().getFullName(), r.getUser().getEmail(), r.getUser().getPhone(),
                    r.getStatus(), r.getSourceChannel(), r.getChatSessionId(), r.getRegisteredByUserId(),
                    r.getOrderCode(), r.getFinalAmount(), r.getPaymentMethod(), r.getPaymentStatus(),
                    r.getNote(), r.getReminderSentAt(), r.getCreatedAt()
            );
        }
    }

    public record ClassRegistrationDto(
            Long registrationId, Long id, Long classId, String classCode, String className,
            String category, String level, String instructorName,
            LocalDate scheduleDate, LocalTime startTime, LocalTime endTime,
            String location, String learningFormat,
            Integer capacity, Integer enrolledCount, int availableSlots,
            String scheduleStatus, String registrationStatus,
            String orderCode, BigDecimal amount, BigDecimal discountAmount, BigDecimal finalAmount,
            String promotionCode, String paymentMethod, String paymentStatus,
            String transactionRef, String proofNote, java.time.LocalDateTime paidAt
    ) {
        public static ClassRegistrationDto from(ClassRegistration r) {
            ScheduleDto s = ScheduleDto.from(r.getSchedule());
            return new ClassRegistrationDto(
                    r.getId(), s.id(), s.classId(), s.classCode(), s.className(),
                    s.category(), s.level(), s.instructorName(),
                    s.scheduleDate(), s.startTime(), s.endTime(),
                    s.location(), s.learningFormat(),
                    s.capacity(), s.enrolledCount(), s.availableSlots(),
                    s.status(), r.getStatus(),
                    r.getOrderCode(), r.getAmount(), r.getDiscountAmount(), r.getFinalAmount(),
                    r.getPromotionCode(), r.getPaymentMethod(), r.getPaymentStatus(),
                    r.getTransactionRef(), r.getProofNote(), r.getPaidAt()
            );
        }
    }
}

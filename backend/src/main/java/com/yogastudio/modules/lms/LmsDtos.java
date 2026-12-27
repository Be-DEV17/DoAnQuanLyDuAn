package com.yogastudio.modules.lms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class LmsDtos {

    public record PublicLessonOutlineDto(
            Long id, String title, Integer durationSeconds, Integer sortOrder, boolean previewFree, String status
    ) {}

    public record PublicModuleOutlineDto(
            Long id, String title, Integer sortOrder, List<PublicLessonOutlineDto> lessons
    ) {}

    public record CourseSummaryDto(
            Long id, String code, String slug, String title, String category,
            Long instructorId, String instructorName, String summary, String thumbnailUrl,
            String introVideoUrl, BigDecimal price, BigDecimal salePrice, BigDecimal effectivePrice,
            boolean contactForPrice, String priceDisplay,
            String accessType, Integer accessDurationDays, String accessDisplay,
            String status, boolean purchasable, Long version,
            Double averageRating, long reviewCount
    ) {
        public static CourseSummaryDto from(OnlineCourse c) {
            return from(c, null, 0L);
        }

        public static CourseSummaryDto from(OnlineCourse c, Double averageRating, long reviewCount) {
            boolean contact = Boolean.TRUE.equals(c.getContactForPrice()) || c.getPrice() == null;
            BigDecimal eff = c.getEffectivePrice();
            String priceDisplay = contact ? "Liên hệ" : eff.stripTrailingZeros().toPlainString() + " VND";
            String accessDisplay = "LIFETIME".equalsIgnoreCase(c.getAccessType())
                    ? "Học mãi mãi"
                    : (c.getAccessDurationDays() != null ? c.getAccessDurationDays() + " ngày" : "Theo chính sách");
            boolean purchasable = "PUBLISHED".equalsIgnoreCase(c.getStatus()) && !contact;
            return new CourseSummaryDto(
                    c.getId(), c.getCode(), c.getSlug(), c.getTitle(), c.getCategory(),
                    c.getInstructor() != null ? c.getInstructor().getId() : null,
                    c.getInstructor() != null ? c.getInstructor().getFullName() : null,
                    c.getSummary(), c.getThumbnailUrl(), c.getIntroVideoUrl(),
                    contact ? null : c.getPrice(), contact ? null : c.getSalePrice(), eff,
                    contact, priceDisplay, c.getAccessType(), c.getAccessDurationDays(), accessDisplay,
                    c.getStatus(), purchasable, c.getVersion(),
                    averageRating, reviewCount
            );
        }
    }

    public record CourseDetailDto(
            CourseSummaryDto course, String description, List<PublicModuleOutlineDto> outline
    ) {}

    public record OrderDto(
            Long id, String orderCode, Long userId, String studentName, String studentEmail,
            Long courseId, String courseTitle, BigDecimal originalPrice, BigDecimal effectivePrice,
            BigDecimal discountAmount, BigDecimal finalAmount, String promotionCode,
            String paymentMethod, String status, String note, LocalDateTime createdAt
    ) {
        public static OrderDto from(CourseOrder o) {
            return new OrderDto(
                    o.getId(), o.getOrderCode(), o.getUser().getId(), o.getUser().getFullName(), o.getUser().getEmail(),
                    o.getCourse().getId(), o.getCourseTitleSnapshot(), o.getOriginalPriceSnapshot(),
                    o.getEffectivePriceSnapshot(), o.getDiscountAmount(), o.getFinalAmount(),
                    o.getPromotionCode(), o.getPaymentMethod(), o.getStatus(), o.getNote(), o.getCreatedAt()
            );
        }
    }

    public record EnrollmentDto(
            Long id, Long userId, String studentEmail, Long courseId, String courseCode, String courseTitle,
            String thumbnailUrl, String grantSource, String status, LocalDateTime grantedAt,
            LocalDateTime expiresAt, String revokedReason, Integer progressPercent,
            Integer totalSessions, Integer usedSessions, Integer remainingSessions,
            boolean pendingCancellation
    ) {
        public static EnrollmentDto from(CourseEnrollment e) {
            return from(e, false);
        }

        public static EnrollmentDto from(CourseEnrollment e, boolean pendingCancellation) {
            return new EnrollmentDto(
                    e.getId(), e.getUser().getId(), e.getUser().getEmail(),
                    e.getCourse().getId(), e.getCourse().getCode(), e.getCourse().getTitle(),
                    e.getCourse().getThumbnailUrl(), e.getGrantSource(), e.getStatus(),
                    e.getGrantedAt(), e.getExpiresAt(), e.getRevokedReason(), e.getProgressPercent(),
                    e.getTotalSessions(), e.getUsedSessions(), e.getRemainingSessions(),
                    pendingCancellation
            );
        }
    }

    public record CurriculumLessonDto(
            Long id, String title, String content, Integer durationSeconds, Integer sortOrder,
            boolean previewFree, String status, boolean completed, Integer watchedSeconds
    ) {}

    public record CurriculumModuleDto(
            Long id, String title, Integer sortOrder, List<CurriculumLessonDto> lessons
    ) {}

    public record CurriculumResponse(
            Long courseId, String courseTitle, String enrollmentStatus, Integer progressPercent,
            LocalDateTime expiresAt, List<CurriculumModuleDto> modules
    ) {}

    public record VideoPlaybackResponse(
            Long lessonId, Long courseId, String title, String content, Integer durationSeconds,
            String signedVideoUrl, String playbackToken, LocalDateTime tokenExpiresAt,
            Integer lastWatchedSeconds, boolean completed
    ) {}

    public record CourseRequest(
            @NotBlank(message = "Mã khóa học không được để trống") String code,
            @NotBlank(message = "Slug không được để trống") String slug,
            @NotBlank(message = "Tên khóa học không được để trống") String title,
            @NotBlank(message = "Danh mục không được để trống") String category,
            Long instructorId,
            String summary,
            String description,
            String thumbnailUrl,
            String introVideoUrl,
            BigDecimal price,
            BigDecimal salePrice,
            Boolean contactForPrice,
            String accessType,
            Integer accessDurationDays,
            String status,
            Long version
    ) {}

    public record ModuleRequest(
            @NotBlank(message = "Tên chương/module không được để trống") String title,
            Integer sortOrder,
            Long version
    ) {}

    public record LessonRequest(
            @NotBlank(message = "Tên bài học không được để trống") String title,
            String content,
            String videoUrl,
            Integer durationSeconds,
            Integer sortOrder,
            Boolean previewFree,
            String status,
            Long version
    ) {}

    public record CreateOrderRequest(
            @NotNull(message = "courseId không được để trống") Long courseId,
            String promotionCode,
            BigDecimal expectedPrice,
            Boolean createNewIfPendingExists
    ) {}

    public record ActivateCodeRequest(
            @NotBlank(message = "Mã kích hoạt không được để trống") String code
    ) {}

    public record CreateActivationCodeRequest(
            @NotNull(message = "courseId không được để trống") Long courseId,
            String code,
            Integer maxUses,
            LocalDateTime expiresAt
    ) {}

    public record ProgressUpdateRequest(
            Integer watchedSeconds,
            Boolean completed
    ) {}

    public record SubmitReviewRequest(
            @NotNull(message = "Vui lòng chọn số sao đánh giá (1-5)") Integer rating,
            String comment
    ) {}

    public record CancelEnrollmentRequest(
            String reason
    ) {}

    public record ReviewCancellationRequest(
            String reviewNote
    ) {}
}

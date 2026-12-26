package com.yogastudio.modules.lms;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CourseReviewService {

    private final CourseReviewRepository reviewRepository;
    private final OnlineCourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository progressRepository;
    private final UserRepository userRepository;

    public CourseReviewService(CourseReviewRepository reviewRepository,
                               OnlineCourseRepository courseRepository,
                               CourseEnrollmentRepository enrollmentRepository,
                               LessonProgressRepository progressRepository,
                               UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.progressRepository = progressRepository;
        this.userRepository = userRepository;
    }

    public record ReviewItemDto(
            Long id, Long courseId, Long userId, String userName,
            int rating, String comment, LocalDateTime createdAt, LocalDateTime updatedAt
    ) {
        public static ReviewItemDto from(CourseReview r) {
            return new ReviewItemDto(
                    r.getId(), r.getCourseId(), r.getUser().getId(), r.getUser().getFullName(),
                    r.getRating() != null ? r.getRating().intValue() : 5,
                    r.getComment(), r.getCreatedAt(), r.getUpdatedAt()
            );
        }
    }

    public record ReviewSummaryDto(
            Long courseId, Double averageRating, long totalReviews,
            Map<Integer, Long> distribution, List<ReviewItemDto> reviews
    ) {}

    public record ReviewEligibilityDto(
            boolean eligible, boolean hasEnrollment, long participatedLessons,
            String reason, ReviewItemDto existingReview
    ) {}

    @Transactional(readOnly = true)
    public ReviewSummaryDto getCourseReviews(Long courseId) {
        courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học"));
        List<CourseReview> list = reviewRepository.findByCourseIdOrderByUpdatedAtDesc(courseId);
        Map<Integer, Long> dist = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            dist.put(star, 0L);
        }
        double sum = 0;
        for (CourseReview r : list) {
            int star = r.getRating() != null ? r.getRating().intValue() : 5;
            dist.put(star, dist.getOrDefault(star, 0L) + 1);
            sum += star;
        }
        Double avg = list.isEmpty() ? null : Math.round((sum / list.size()) * 10.0) / 10.0;
        return new ReviewSummaryDto(
                courseId, avg, list.size(), dist,
                list.stream().map(ReviewItemDto::from).toList()
        );
    }

    @Transactional(readOnly = true)
    public ReviewEligibilityDto checkEligibility(Long userId, Long courseId) {
        Optional<CourseEnrollment> enrollOpt = enrollmentRepository.findByUserIdAndCourseId(userId, courseId);
        ReviewItemDto existing = reviewRepository.findByCourseIdAndUserId(courseId, userId)
                .map(ReviewItemDto::from).orElse(null);

        if (enrollOpt.isEmpty()) {
            return new ReviewEligibilityDto(
                    false, false, 0,
                    "Chỉ học viên đã mua/đăng ký và tham gia học mới có thể gửi đánh giá thực tế.",
                    existing
            );
        }
        CourseEnrollment enrollment = enrollOpt.get();
        long participated = countParticipatedLessons(enrollment);
        if (participated <= 0) {
            return new ReviewEligibilityDto(
                    false, true, 0,
                    "Bạn đã sở hữu khóa học này. Hãy vào học ít nhất 1 bài học để gửi đánh giá thực tế.",
                    existing
            );
        }
        return new ReviewEligibilityDto(
                true, true, participated,
                "Bạn đủ điều kiện gửi đánh giá thực tế cho khóa học này.",
                existing
        );
    }

    @Transactional
    public ReviewItemDto submitReview(Long userId, Long courseId, Integer rating, String comment) {
        if (rating == null || rating < 1 || rating > 5) {
            throw new BusinessException("Số sao đánh giá phải từ 1 đến 5");
        }
        courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản học viên"));

        ReviewEligibilityDto elig = checkEligibility(userId, courseId);
        if (!elig.eligible()) {
            throw new BusinessException(elig.reason(), HttpStatus.FORBIDDEN);
        }

        CourseReview review = reviewRepository.findByCourseIdAndUserId(courseId, userId)
                .orElseGet(() -> {
                    CourseReview r = new CourseReview();
                    r.setCourseId(courseId);
                    r.setUser(user);
                    return r;
                });
        review.setRating(rating.shortValue());
        review.setComment(comment != null ? comment.trim() : null);
        review = reviewRepository.save(review);
        return ReviewItemDto.from(review);
    }

    public long countParticipatedLessons(CourseEnrollment enrollment) {
        List<LessonProgress> list = progressRepository.findByEnrollmentId(enrollment.getId());
        long count = list.stream()
                .filter(lp -> Boolean.TRUE.equals(lp.getCompleted()) || (lp.getWatchedSeconds() != null && lp.getWatchedSeconds() > 0))
                .count();
        if (count == 0 && enrollment.getProgressPercent() != null && enrollment.getProgressPercent() > 0) {
            return 1;
        }
        return count;
    }

    @Transactional(readOnly = true)
    public Map<Long, RatingStats> computeAllRatingStats() {
        List<CourseReview> all = reviewRepository.findAll();
        Map<Long, List<Integer>> grouped = new HashMap<>();
        for (CourseReview r : all) {
            grouped.computeIfAbsent(r.getCourseId(), k -> new ArrayList<>())
                    .add(r.getRating() != null ? r.getRating().intValue() : 5);
        }
        Map<Long, RatingStats> result = new HashMap<>();
        for (var entry : grouped.entrySet()) {
            List<Integer> vals = entry.getValue();
            double avg = vals.stream().mapToInt(Integer::intValue).average().orElse(0.0);
            result.put(entry.getKey(), new RatingStats(Math.round(avg * 10.0) / 10.0, vals.size()));
        }
        return result;
    }

    public record RatingStats(Double averageRating, long reviewCount) {}
}

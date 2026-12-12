package com.yogastudio.modules.lms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    List<CourseReview> findByCourseIdOrderByUpdatedAtDesc(Long courseId);
    Optional<CourseReview> findByCourseIdAndUserId(Long courseId, Long userId);
}

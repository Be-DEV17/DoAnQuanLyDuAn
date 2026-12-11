package com.yogastudio.modules.lms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {
    List<CourseEnrollment> findByUserIdOrderByGrantedAtDesc(Long userId);
    Optional<CourseEnrollment> findByUserIdAndCourseId(Long userId, Long courseId);
    Optional<CourseEnrollment> findByOrderId(Long orderId);
    List<CourseEnrollment> findAllByOrderByGrantedAtDesc();
}

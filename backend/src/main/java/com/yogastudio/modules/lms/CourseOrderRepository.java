package com.yogastudio.modules.lms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CourseOrderRepository extends JpaRepository<CourseOrder, Long> {
    Optional<CourseOrder> findByOrderCodeIgnoreCase(String orderCode);
    List<CourseOrder> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<CourseOrder> findFirstByUserIdAndCourseIdAndStatusInOrderByCreatedAtDesc(Long userId, Long courseId, List<String> statuses);
    List<CourseOrder> findAllByOrderByCreatedAtDesc();
}

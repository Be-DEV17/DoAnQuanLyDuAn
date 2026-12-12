package com.yogastudio.modules.lms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseLessonRepository extends JpaRepository<CourseLesson, Long> {
    List<CourseLesson> findByCourseIdOrderBySortOrderAscIdAsc(Long courseId);
    List<CourseLesson> findByModuleIdOrderBySortOrderAscIdAsc(Long moduleId);
    long countByCourseIdAndStatus(Long courseId, String status);
}

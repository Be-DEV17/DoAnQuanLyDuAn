package com.yogastudio.modules.lms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OnlineCourseRepository extends JpaRepository<OnlineCourse, Long> {
    Optional<OnlineCourse> findByCodeIgnoreCase(String code);
    Optional<OnlineCourse> findBySlugIgnoreCase(String slug);
    List<OnlineCourse> findByStatusInOrderByIdAsc(List<String> statuses);
}

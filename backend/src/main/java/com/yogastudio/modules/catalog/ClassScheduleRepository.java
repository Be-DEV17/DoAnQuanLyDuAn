package com.yogastudio.modules.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ClassScheduleRepository extends JpaRepository<ClassSchedule, Long> {
    List<ClassSchedule> findByScheduleDateBetweenOrderByScheduleDateAscStartTimeAsc(LocalDate from, LocalDate to);
    List<ClassSchedule> findByYogaClassIdOrderByScheduleDateAscStartTimeAsc(Long classId);
}

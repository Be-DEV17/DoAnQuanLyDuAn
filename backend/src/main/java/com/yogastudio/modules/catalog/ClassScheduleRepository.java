package com.yogastudio.modules.catalog;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ClassScheduleRepository extends JpaRepository<ClassSchedule, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ClassSchedule s WHERE s.id = :id")
    Optional<ClassSchedule> findByIdForUpdate(@Param("id") Long id);

    List<ClassSchedule> findByScheduleDateBetweenOrderByScheduleDateAscStartTimeAsc(LocalDate from, LocalDate to);
    List<ClassSchedule> findByYogaClassIdOrderByScheduleDateAscStartTimeAsc(Long classId);
}

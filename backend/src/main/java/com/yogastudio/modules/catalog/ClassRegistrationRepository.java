package com.yogastudio.modules.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClassRegistrationRepository extends JpaRepository<ClassRegistration, Long> {
    Optional<ClassRegistration> findByScheduleIdAndUserId(Long scheduleId, Long userId);
    List<ClassRegistration> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, String status);
    List<ClassRegistration> findAllByOrderByCreatedAtDesc();
    List<ClassRegistration> findByStatusAndReminderSentAtIsNull(String status);
    long countByScheduleIdAndStatus(Long scheduleId, String status);
}

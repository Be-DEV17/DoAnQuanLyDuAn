package com.yogastudio.modules.lms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CancellationRequestRepository extends JpaRepository<CancellationRequest, Long> {
    List<CancellationRequest> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<CancellationRequest> findAllByOrderByCreatedAtDesc();
    Optional<CancellationRequest> findFirstByEnrollmentIdAndRequestStatus(Long enrollmentId, String requestStatus);
    boolean existsByEnrollmentIdAndRequestStatus(Long enrollmentId, String requestStatus);
}

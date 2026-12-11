package com.yogastudio.modules.audit;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop100ByOrderByCreatedAtDesc();
    List<AuditLog> findByEntityTypeIgnoreCaseOrderByCreatedAtDesc(String entityType);
    List<AuditLog> findByActorIdOrderByCreatedAtDesc(Long actorId);
}

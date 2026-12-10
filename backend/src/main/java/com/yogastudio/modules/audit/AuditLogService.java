package com.yogastudio.modules.audit;

import com.yogastudio.security.AuthPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuthPrincipal actor, String action, String entityType, Object entityId, String summary) {
        AuditLog log = new AuditLog();
        if (actor != null) {
            log.setActorId(actor.getId());
            log.setActorEmail(actor.getEmail());
            log.setActorRole(actor.getRole());
        } else {
            log.setActorEmail("SYSTEM");
            log.setActorRole("SYSTEM");
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId != null ? String.valueOf(entityId) : null);
        log.setSummary(summary);
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> listRecent(String entityType, Long actorId) {
        if (entityType != null && !entityType.isBlank()) {
            return auditLogRepository.findByEntityTypeIgnoreCaseOrderByCreatedAtDesc(entityType.trim());
        }
        if (actorId != null) {
            return auditLogRepository.findByActorIdOrderByCreatedAtDesc(actorId);
        }
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc();
    }
}

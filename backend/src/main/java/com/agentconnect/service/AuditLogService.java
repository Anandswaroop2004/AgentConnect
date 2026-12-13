package com.agentconnect.service;

import com.agentconnect.entity.AuditLog;
import com.agentconnect.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);
    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditLog.ActorType actorType,
                       Long actorId,
                       String actorName,
                       String action,
                       String resourceType,
                       String resourceId,
                       AuditLog.AuditStatus status,
                       String details) {
        try {
            AuditLog entry = new AuditLog();
            entry.setActorType(actorType);
            entry.setActorId(actorId);
            entry.setActorName(actorName);
            entry.setAction(action);
            entry.setResourceType(resourceType);
            entry.setResourceId(resourceId);
            entry.setStatus(status);
            entry.setDetails(details != null && details.length() > 980 ? details.substring(0, 980) : details);
            auditLogRepository.save(entry);
        } catch (Exception ex) {
            log.warn("Failed to persist audit log for action {}: {}", action, ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getRecentLogs(Pageable pageable) {
        return auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
}

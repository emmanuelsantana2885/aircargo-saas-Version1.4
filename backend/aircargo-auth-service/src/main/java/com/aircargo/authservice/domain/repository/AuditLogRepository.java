package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.AuditLog;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto del histórico {@code audit_log} previo al event sourcing.
 *
 * <p>Se conserva solo para que el query side pueda fusionar la historia antigua
 * y para que la retención pueda purgarla; las escrituras nuevas van al event
 * store.</p>
 */
public interface AuditLogRepository {

    AuditLog save(AuditLog auditLog);

    Optional<AuditLog> findById(UUID id);

    List<AuditLog> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<AuditLog> findAllByOrderByCreatedAtDesc();

    List<AuditLog> findByActionOrderByCreatedAtDesc(String action);

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId);

    List<AuditLog> findSecurityEvents(List<String> actions, String entityType);

    long deleteByCreatedAtBefore(OffsetDateTime cutoff);

    long count();
}

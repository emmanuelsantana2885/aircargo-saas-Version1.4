package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.AuditLog;

import java.util.List;
import java.util.UUID;

/** Puerto de persistencia de auditoría. */
public interface AuditLogRepository {
    AuditLog save(AuditLog auditLog);

    List<AuditLog> findByEntityTypeOrderByCreatedAtDesc(String entityType);

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId);

    List<AuditLog> findAll();
}

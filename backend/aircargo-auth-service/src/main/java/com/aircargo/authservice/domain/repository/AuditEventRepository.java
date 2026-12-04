package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.AuditEvent;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto del event store de auditoría: solo altas y lecturas.
 *
 * <p>No hay actualización a propósito — un evento es un hecho inmutable. El
 * borrado existe únicamente para la retención (política de privacidad).</p>
 */
public interface AuditEventRepository {

    AuditEvent save(AuditEvent event);

    Optional<AuditEvent> findById(UUID id);

    List<AuditEvent> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<AuditEvent> findAllByOrderByCreatedAtDesc();

    List<AuditEvent> findByEventTypeOrderByCreatedAtDesc(String eventType);

    List<AuditEvent> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId);

    List<AuditEvent> findSecurityEvents(List<String> eventTypes, String entityType);

    long deleteByCreatedAtBefore(OffsetDateTime cutoff);

    long count();
}

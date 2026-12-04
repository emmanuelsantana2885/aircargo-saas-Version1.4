package com.aircargo.authservice.application.query;

import com.aircargo.authservice.domain.model.AuditEvent;
import com.aircargo.authservice.domain.model.AuditEventType;
import com.aircargo.authservice.domain.model.AuditLog;
import com.aircargo.authservice.domain.repository.AuditEventRepository;
import com.aircargo.authservice.domain.repository.AuditLogRepository;
import com.aircargo.authservice.application.dto.AuditLogDTO;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Query side del split CQRS de auditoría.
 *
 * <p>Todas las lecturas salen del event store (append-only) y se fusionan con
 * la tabla legacy {@code audit_log}, congelada, para que la historia anterior a
 * la migración siga visible. Depende solo de puertos de dominio.</p>
 */
public class AuditQueryService {

    private final AuditEventRepository eventRepository;
    private final AuditLogRepository legacyRepository;

    public AuditQueryService(AuditEventRepository eventRepository, AuditLogRepository legacyRepository) {
        this.eventRepository = eventRepository;
        this.legacyRepository = legacyRepository;
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> findByUser(UUID userId) {
        return merge(
                eventRepository.findByUserIdOrderByCreatedAtDesc(userId),
                legacyRepository.findByUserIdOrderByCreatedAtDesc(userId));
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> findByAction(String action) {
        return merge(
                eventRepository.findByEventTypeOrderByCreatedAtDesc(action),
                legacyRepository.findByActionOrderByCreatedAtDesc(action));
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> findAll() {
        return merge(
                eventRepository.findAllByOrderByCreatedAtDesc(),
                legacyRepository.findAllByOrderByCreatedAtDesc());
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> findByEntity(String entityType, String entityId) {
        List<AuditEvent> events = eventRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId);
        List<AuditLog> legacy = "USER".equalsIgnoreCase(entityType) || entityId == null
                ? new ArrayList<>()
                : filterLegacyByEntity(legacyRepository.findAllByOrderByCreatedAtDesc(), entityType, entityId);
        return merge(events, legacy);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> findSecurityEvents() {
        List<String> types = AuditEventType.SECURITY_ACTIONS;
        List<AuditEvent> events = eventRepository.findSecurityEvents(types, "USER");
        List<AuditLog> legacy = legacyRepository.findSecurityEvents(types, "USER");
        return merge(events, legacy).stream()
                .filter(dto -> dto.getAction() != null && (
                        types.contains(dto.getAction()) || "USER".equals(dto.getEntityType())))
                .toList();
    }

    private List<AuditLog> filterLegacyByEntity(List<AuditLog> all, String entityType, String entityId) {
        return all.stream()
                .filter(a -> entityType.equals(a.getEntityType())
                        && (entityId == null || entityId.equals(a.getEntityId())))
                .toList();
    }

    private List<AuditLogDTO> merge(List<AuditEvent> events, List<AuditLog> legacy) {
        List<AuditLogDTO> merged = new ArrayList<>(events.size() + legacy.size());
        for (AuditEvent e : events) {
            merged.add(AuditLogDTO.builder()
                    .id(e.getId())
                    .userId(e.getUserId())
                    .email(e.getEmail())
                    .fullName(e.getFullName())
                    .action(e.getEventType())
                    .entityType(e.getEntityType())
                    .entityId(e.getEntityId())
                    .details(e.getPayload())
                    .beforeValue(e.getBeforeValue())
                    .afterValue(e.getAfterValue())
                    .ipAddress(e.getIpAddress())
                    .createdAt(e.getCreatedAt())
                    .build());
        }
        for (AuditLog a : legacy) {
            merged.add(AuditLogDTO.fromDomain(a));
        }
        merged.sort(Comparator.comparing(AuditLogDTO::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return merged;
    }
}

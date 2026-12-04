package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.domain.model.AuditLog;
import com.aircargo.authservice.domain.repository.AuditLogRepository;
import com.aircargo.authservice.infrastructure.persistence.entity.AuditLogJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.AuditLogJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementación JPA del puerto del histórico {@code audit_log}.
 *
 * <p>El query side fusiona esta tabla con el event store para no perder los
 * registros anteriores a la migración a event sourcing.</p>
 */
@Component
public class AuditLogJpaAdapter implements AuditLogRepository {

    private final AuditLogJpaRepository repository;

    public AuditLogJpaAdapter(AuditLogJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public AuditLog save(AuditLog auditLog) {
        return toDomain(repository.save(toEntity(auditLog)));
    }

    @Override
    public Optional<AuditLog> findById(UUID id) {
        return repository.findById(id).map(AuditLogJpaAdapter::toDomain);
    }

    @Override
    public List<AuditLog> findByUserIdOrderByCreatedAtDesc(UUID userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(AuditLogJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AuditLog> findAllByOrderByCreatedAtDesc() {
        return repository.findAllByOrderByCreatedAtDesc().stream()
                .map(AuditLogJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByActionOrderByCreatedAtDesc(String action) {
        return repository.findByActionOrderByCreatedAtDesc(action).stream()
                .map(AuditLogJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId) {
        return repository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId).stream()
                .map(AuditLogJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AuditLog> findSecurityEvents(List<String> actions, String entityType) {
        return repository.findSecurityEvents(actions, entityType).stream()
                .map(AuditLogJpaAdapter::toDomain).toList();
    }

    @Override
    public long deleteByCreatedAtBefore(OffsetDateTime cutoff) {
        return repository.deleteByCreatedAtBefore(cutoff);
    }

    @Override
    public long count() {
        return repository.count();
    }

    private static AuditLogJpaEntity toEntity(AuditLog log) {
        AuditLogJpaEntity entity = new AuditLogJpaEntity();
        BeanUtils.copyProperties(log, entity);
        return entity;
    }

    private static AuditLog toDomain(AuditLogJpaEntity entity) {
        AuditLog log = new AuditLog();
        BeanUtils.copyProperties(entity, log);
        return log;
    }
}

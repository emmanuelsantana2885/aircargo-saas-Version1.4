package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.domain.model.AuditEvent;
import com.aircargo.authservice.domain.repository.AuditEventRepository;
import com.aircargo.authservice.infrastructure.persistence.entity.AuditEventJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.AuditEventJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementación JPA del puerto {@link AuditEventRepository}.
 *
 * <p>Traduce entre el modelo de dominio (sin anotaciones) y la entidad JPA; el
 * dominio nunca ve Hibernate.</p>
 */
@Component
public class AuditEventJpaAdapter implements AuditEventRepository {

    private final AuditEventJpaRepository repository;

    public AuditEventJpaAdapter(AuditEventJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public AuditEvent save(AuditEvent event) {
        return toDomain(repository.save(toEntity(event)));
    }

    @Override
    public Optional<AuditEvent> findById(UUID id) {
        return repository.findById(id).map(AuditEventJpaAdapter::toDomain);
    }

    @Override
    public List<AuditEvent> findByUserIdOrderByCreatedAtDesc(UUID userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(AuditEventJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AuditEvent> findAllByOrderByCreatedAtDesc() {
        return repository.findAllByOrderByCreatedAtDesc().stream()
                .map(AuditEventJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AuditEvent> findByEventTypeOrderByCreatedAtDesc(String eventType) {
        return repository.findByEventTypeOrderByCreatedAtDesc(eventType).stream()
                .map(AuditEventJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AuditEvent> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId) {
        return repository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId).stream()
                .map(AuditEventJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AuditEvent> findSecurityEvents(List<String> eventTypes, String entityType) {
        return repository.findSecurityEvents(eventTypes, entityType).stream()
                .map(AuditEventJpaAdapter::toDomain).toList();
    }

    @Override
    public long deleteByCreatedAtBefore(OffsetDateTime cutoff) {
        return repository.deleteByCreatedAtBefore(cutoff);
    }

    @Override
    public long count() {
        return repository.count();
    }

    private static AuditEventJpaEntity toEntity(AuditEvent event) {
        AuditEventJpaEntity entity = new AuditEventJpaEntity();
        BeanUtils.copyProperties(event, entity);
        return entity;
    }

    private static AuditEvent toDomain(AuditEventJpaEntity entity) {
        AuditEvent event = new AuditEvent();
        BeanUtils.copyProperties(entity, event);
        return event;
    }
}

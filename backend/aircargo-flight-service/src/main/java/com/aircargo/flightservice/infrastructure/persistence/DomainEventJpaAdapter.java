package com.aircargo.flightservice.infrastructure.persistence;

import com.aircargo.common.event.DomainEvent;
import com.aircargo.common.event.EventStore;
import com.aircargo.flightservice.infrastructure.persistence.entity.DomainEventJpaEntity;
import com.aircargo.flightservice.infrastructure.persistence.repository.DomainEventJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Implementación JPA del puerto {@link EventStore} (event sourcing, Paso 3).
 *
 * <p>Traduce entre el record de dominio {@link DomainEvent} (sin anotaciones)
 * y la entidad JPA append-only. El dominio nunca ve Hibernate.</p>
 */
@Component
public class DomainEventJpaAdapter implements EventStore {

    private final DomainEventJpaRepository repository;

    public DomainEventJpaAdapter(DomainEventJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void append(DomainEvent event) {
        DomainEventJpaEntity entity = toEntity(event);
        repository.save(entity);
    }

    @Override
    public List<DomainEvent> load(String aggregateType, String aggregateId) {
        return repository.findByAggregateTypeAndAggregateIdOrderByVersionAsc(aggregateType, aggregateId)
                .stream().map(DomainEventJpaAdapter::toDomain).toList();
    }

    @Override
    public List<DomainEvent> loadAfter(String aggregateType, String aggregateId, int version) {
        return repository.findByAggregateTypeAndAggregateIdAndVersionGreaterThanOrderByVersionAsc(
                aggregateType, aggregateId, version)
                .stream().map(DomainEventJpaAdapter::toDomain).toList();
    }

    @Override
    public int currentVersion(String aggregateType, String aggregateId) {
        return repository.currentVersion(aggregateType, aggregateId);
    }

    @Override
    public boolean exists(String aggregateType, String aggregateId) {
        return repository.existsByAggregateTypeAndAggregateId(aggregateType, aggregateId);
    }

    private static DomainEventJpaEntity toEntity(DomainEvent event) {
        DomainEventJpaEntity entity = new DomainEventJpaEntity();
        entity.setId(event.id());
        entity.setAggregateType(event.aggregateType());
        entity.setAggregateId(event.aggregateId());
        entity.setEventType(event.eventType());
        entity.setPayload(event.payload());
        entity.setVersion(event.version());
        entity.setUserId(event.userId());
        entity.setIpAddress(event.ipAddress());
        entity.setCreatedAt(event.createdAt());
        return entity;
    }

    private static DomainEvent toDomain(DomainEventJpaEntity entity) {
        return new DomainEvent(
                entity.getId(),
                entity.getAggregateType(),
                entity.getAggregateId(),
                entity.getEventType(),
                entity.getPayload(),
                entity.getVersion(),
                entity.getUserId(),
                entity.getIpAddress(),
                entity.getCreatedAt()
        );
    }
}
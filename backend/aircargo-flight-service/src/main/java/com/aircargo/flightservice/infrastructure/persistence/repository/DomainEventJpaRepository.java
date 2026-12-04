package com.aircargo.flightservice.infrastructure.persistence.repository;

import com.aircargo.flightservice.infrastructure.persistence.entity.DomainEventJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Append-only access to the domain event store. There is deliberately no
 * update/delete API here: events are immutable facts (event sourcing).
 */
public interface DomainEventJpaRepository extends JpaRepository<DomainEventJpaEntity, UUID> {

    List<DomainEventJpaEntity> findByAggregateTypeAndAggregateIdOrderByVersionAsc(String aggregateType, String aggregateId);

    List<DomainEventJpaEntity> findByAggregateTypeAndAggregateIdAndVersionGreaterThanOrderByVersionAsc(
            String aggregateType, String aggregateId, int version);

    @Query("SELECT COALESCE(MAX(e.version), 0) FROM DomainEventJpaEntity e " +
            "WHERE e.aggregateType = :aggregateType AND e.aggregateId = :aggregateId")
    int currentVersion(@Param("aggregateType") String aggregateType,
                       @Param("aggregateId") String aggregateId);

    boolean existsByAggregateTypeAndAggregateId(String aggregateType, String aggregateId);
}
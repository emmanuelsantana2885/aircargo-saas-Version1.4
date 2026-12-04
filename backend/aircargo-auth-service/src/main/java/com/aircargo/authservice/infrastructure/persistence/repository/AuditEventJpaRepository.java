package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.AuditEventJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Read access to the append-only event store. There is deliberately no
 * delete/update API here: events are immutable facts.
 */
public interface AuditEventJpaRepository extends JpaRepository<AuditEventJpaEntity, UUID> {

    List<AuditEventJpaEntity> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<AuditEventJpaEntity> findAllByOrderByCreatedAtDesc();

    List<AuditEventJpaEntity> findByEventTypeOrderByCreatedAtDesc(String eventType);

    List<AuditEventJpaEntity> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId);

    @Query("SELECT e FROM AuditEventJpaEntity e WHERE e.eventType IN :types OR e.entityType = :entityType ORDER BY e.createdAt DESC")
    List<AuditEventJpaEntity> findSecurityEvents(@Param("types") List<String> types, @Param("entityType") String entityType);

    long deleteByCreatedAtBefore(java.time.OffsetDateTime cutoff);
}

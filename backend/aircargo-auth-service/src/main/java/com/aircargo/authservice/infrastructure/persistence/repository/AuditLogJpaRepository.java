package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.AuditLogJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AuditLogJpaRepository extends JpaRepository<AuditLogJpaEntity, UUID> {
    List<AuditLogJpaEntity> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<AuditLogJpaEntity> findAllByOrderByCreatedAtDesc();
    List<AuditLogJpaEntity> findByActionOrderByCreatedAtDesc(String action);
    List<AuditLogJpaEntity> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId);

    @Query("SELECT a FROM AuditLogJpaEntity a WHERE a.action IN :actions OR a.entityType = :entityType ORDER BY a.createdAt DESC")
    List<AuditLogJpaEntity> findSecurityEvents(@Param("actions") List<String> actions, @Param("entityType") String entityType);

    long deleteByCreatedAtBefore(java.time.OffsetDateTime cutoff);
}

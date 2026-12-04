package com.aircargo.auditreportsservice.infrastructure.persistence.repository;

import com.aircargo.auditreportsservice.infrastructure.persistence.entity.UldAwbJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UldAwbJpaRepository extends JpaRepository<UldAwbJpaEntity, UUID> {
    List<UldAwbJpaEntity> findByUldId(UUID uldId);
    List<UldAwbJpaEntity> findByMawbId(UUID mawbId);
    List<UldAwbJpaEntity> findByUldIdIn(List<UUID> uldIds);
}

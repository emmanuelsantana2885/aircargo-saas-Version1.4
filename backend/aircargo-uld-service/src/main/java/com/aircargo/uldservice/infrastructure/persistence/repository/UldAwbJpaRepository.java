package com.aircargo.uldservice.infrastructure.persistence.repository;

import com.aircargo.uldservice.infrastructure.persistence.entity.UldAwbJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UldAwbJpaRepository extends JpaRepository<UldAwbJpaEntity, UUID> {

    List<UldAwbJpaEntity> findByUldId(UUID uldId);

    List<UldAwbJpaEntity> findByUldIdIn(List<UUID> uldIds);

    List<UldAwbJpaEntity> findByMawbId(UUID mawbId);

    List<UldAwbJpaEntity> findByMawbLabel(String mawbLabel);

    Optional<UldAwbJpaEntity> findByUldIdAndMawbId(UUID uldId, UUID mawbId);
}

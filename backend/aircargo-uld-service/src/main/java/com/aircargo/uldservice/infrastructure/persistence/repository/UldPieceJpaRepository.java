package com.aircargo.uldservice.infrastructure.persistence.repository;

import com.aircargo.uldservice.infrastructure.persistence.entity.UldPieceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UldPieceJpaRepository extends JpaRepository<UldPieceJpaEntity, UUID> {

    List<UldPieceJpaEntity> findByUldId(UUID uldId);

    List<UldPieceJpaEntity> findByUldIdAndMawbId(UUID uldId, UUID mawbId);

    Optional<UldPieceJpaEntity> findFirstByUldIdAndMawbIdOrderByPieceNumberDesc(UUID uldId, UUID mawbId);

    long countByUldIdAndMawbId(UUID uldId, UUID mawbId);
}

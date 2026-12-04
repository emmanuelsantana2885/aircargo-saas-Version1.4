package com.aircargo.mawbservice.infrastructure.persistence.repository;

import com.aircargo.mawbservice.infrastructure.persistence.entity.LabelTemplateJpaEntity;
import com.aircargo.mawbservice.domain.model.LabelType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LabelTemplateJpaRepository extends JpaRepository<LabelTemplateJpaEntity, UUID> {

    List<LabelTemplateJpaEntity> findAllByTypeOrderByUpdatedAtDesc(LabelType type);

    Optional<LabelTemplateJpaEntity> findFirstByTypeAndIsDefaultTrue(LabelType type);
}

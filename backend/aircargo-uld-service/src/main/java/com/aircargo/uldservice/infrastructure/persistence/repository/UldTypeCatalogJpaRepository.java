package com.aircargo.uldservice.infrastructure.persistence.repository;

import com.aircargo.uldservice.infrastructure.persistence.entity.UldTypeCatalogJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UldTypeCatalogJpaRepository extends JpaRepository<UldTypeCatalogJpaEntity, UUID> {

    List<UldTypeCatalogJpaEntity> findAllByOrderBySortOrderAscCodeAsc();

    List<UldTypeCatalogJpaEntity> findByIsActiveTrueOrderBySortOrderAscCodeAsc();

    Optional<UldTypeCatalogJpaEntity> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);
}

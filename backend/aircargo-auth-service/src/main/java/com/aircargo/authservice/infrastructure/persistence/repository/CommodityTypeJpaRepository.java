package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.CommodityTypeJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommodityTypeJpaRepository extends JpaRepository<CommodityTypeJpaEntity, UUID> {

    Optional<CommodityTypeJpaEntity> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<CommodityTypeJpaEntity> findByIsActiveTrueOrderBySortOrderAscCodeAsc();

    List<CommodityTypeJpaEntity> findAllByOrderBySortOrderAscCodeAsc();
}

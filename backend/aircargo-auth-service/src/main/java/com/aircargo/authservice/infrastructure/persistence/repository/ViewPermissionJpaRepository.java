package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.ViewPermissionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ViewPermissionJpaRepository extends JpaRepository<ViewPermissionJpaEntity, UUID> {
    Optional<ViewPermissionJpaEntity> findByCode(String code);
    List<ViewPermissionJpaEntity> findByIsActiveTrueOrderByCategoryAscCodeAsc();
    List<ViewPermissionJpaEntity> findAllByOrderByCategoryAscCodeAsc();
    boolean existsByCode(String code);
}

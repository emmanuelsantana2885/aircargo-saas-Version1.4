package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.SiteJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SiteJpaRepository extends JpaRepository<SiteJpaEntity, UUID> {
    Optional<SiteJpaEntity> findByCode(String code);
    List<SiteJpaEntity> findByIsActiveTrue();
    boolean existsByCode(String code);
}

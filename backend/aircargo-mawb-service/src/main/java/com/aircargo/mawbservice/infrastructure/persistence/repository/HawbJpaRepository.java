package com.aircargo.mawbservice.infrastructure.persistence.repository;

import com.aircargo.mawbservice.infrastructure.persistence.entity.HawbJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HawbJpaRepository extends JpaRepository<HawbJpaEntity, UUID> {
    List<HawbJpaEntity> findByMawbId(UUID mawbId);
    Page<HawbJpaEntity> findByMawbId(UUID mawbId, Pageable pageable);

    List<HawbJpaEntity> findByAirlineId(UUID airlineId);
    Page<HawbJpaEntity> findByAirlineId(UUID airlineId, Pageable pageable);

    HawbJpaEntity findByHawbNumber(String hawbNumber);
    boolean existsByHawbNumber(String hawbNumber);
}
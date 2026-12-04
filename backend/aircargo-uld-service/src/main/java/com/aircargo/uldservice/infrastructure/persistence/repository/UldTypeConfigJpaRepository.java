package com.aircargo.uldservice.infrastructure.persistence.repository;

import com.aircargo.uldservice.infrastructure.persistence.entity.UldTypeConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UldTypeConfigJpaRepository extends JpaRepository<UldTypeConfigJpaEntity, UUID> {

    List<UldTypeConfigJpaEntity> findByAirlineId(UUID airlineId);

    void deleteByAirlineId(UUID airlineId);
}

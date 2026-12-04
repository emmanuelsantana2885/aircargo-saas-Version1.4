package com.aircargo.uldservice.infrastructure.persistence.repository;

import com.aircargo.uldservice.infrastructure.persistence.entity.UldFlightOperatorJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UldFlightOperatorJpaRepository extends JpaRepository<UldFlightOperatorJpaEntity, UUID> {

    Optional<UldFlightOperatorJpaEntity> findByUldIdAndFlightId(UUID uldId, UUID flightId);

    List<UldFlightOperatorJpaEntity> findByUldIdInAndFlightId(Collection<UUID> uldIds, UUID flightId);
}

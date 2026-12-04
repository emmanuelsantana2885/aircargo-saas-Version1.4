package com.aircargo.uldservice.infrastructure.persistence.repository;

import com.aircargo.uldservice.domain.model.UldStatus;
import com.aircargo.uldservice.infrastructure.persistence.entity.UldJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UldJpaRepository extends JpaRepository<UldJpaEntity, UUID> {

    List<UldJpaEntity> findByFlightId(UUID flightId);

    Page<UldJpaEntity> findByFlightId(UUID flightId, Pageable pageable);

    List<UldJpaEntity> findByAirlineId(UUID airlineId);

    Page<UldJpaEntity> findByAirlineId(UUID airlineId, Pageable pageable);

    List<UldJpaEntity> findByStatus(UldStatus status);

    Optional<UldJpaEntity> findByUldNumber(String uldNumber);

    List<UldJpaEntity> findByDispatchedFlightId(UUID dispatchedFlightId);
}

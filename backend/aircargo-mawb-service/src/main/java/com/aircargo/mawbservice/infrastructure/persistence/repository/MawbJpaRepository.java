package com.aircargo.mawbservice.infrastructure.persistence.repository;

import com.aircargo.mawbservice.infrastructure.persistence.entity.MawbJpaEntity;
import com.aircargo.mawbservice.domain.model.MawbStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MawbJpaRepository extends JpaRepository<MawbJpaEntity, UUID> {
    List<MawbJpaEntity> findByAirlineId(UUID airlineId);
    Page<MawbJpaEntity> findByAirlineId(UUID airlineId, Pageable pageable);

    List<MawbJpaEntity> findByFlightId(UUID flightId);
    Page<MawbJpaEntity> findByFlightId(UUID flightId, Pageable pageable);

    // Filtros acumulativos: antes faltaban `status` suelto y `flightId + status`,
    // así que pedir "MAWBs RECEIVED" devolvía TODAS las MAWBs (auditoría C-01).
    List<MawbJpaEntity> findByStatus(MawbStatus status);
    Page<MawbJpaEntity> findByStatus(MawbStatus status, Pageable pageable);

    List<MawbJpaEntity> findByFlightIdAndStatus(UUID flightId, MawbStatus status);
    Page<MawbJpaEntity> findByFlightIdAndStatus(UUID flightId, MawbStatus status, Pageable pageable);

    List<MawbJpaEntity> findByAirlineIdAndStatus(UUID airlineId, MawbStatus status);
    Page<MawbJpaEntity> findByAirlineIdAndStatus(UUID airlineId, MawbStatus status, Pageable pageable);

    List<MawbJpaEntity> findByAirlineIdAndFlightId(UUID airlineId, UUID flightId);
    Page<MawbJpaEntity> findByAirlineIdAndFlightId(UUID airlineId, UUID flightId, Pageable pageable);

    List<MawbJpaEntity> findByAirlineIdAndFlightIdAndStatus(UUID airlineId, UUID flightId, MawbStatus status);
    Page<MawbJpaEntity> findByAirlineIdAndFlightIdAndStatus(UUID airlineId, UUID flightId, MawbStatus status, Pageable pageable);

    Optional<MawbJpaEntity> findByAwbNumber(String awbNumber);
    boolean existsByAwbNumber(String awbNumber);
}
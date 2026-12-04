package com.aircargo.flightservice.infrastructure.persistence.repository;

import com.aircargo.flightservice.domain.model.FlightStatus;
import com.aircargo.flightservice.infrastructure.persistence.entity.FlightJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FlightJpaRepository extends JpaRepository<FlightJpaEntity, UUID> {

    List<FlightJpaEntity> findByAirlineId(UUID airlineId);

    List<FlightJpaEntity> findByAirlineIdAndFlightDate(UUID airlineId, LocalDate flightDate);

    List<FlightJpaEntity> findByAirlineIdAndStatus(UUID airlineId, FlightStatus status);

    List<FlightJpaEntity> findByAirlineIdAndFlightNumber(UUID airlineId, String flightNumber);

    Page<FlightJpaEntity> findByAirlineId(UUID airlineId, Pageable pageable);

    Page<FlightJpaEntity> findByAirlineIdAndFlightDate(UUID airlineId, LocalDate flightDate, Pageable pageable);

    Page<FlightJpaEntity> findByAirlineIdAndStatus(UUID airlineId, FlightStatus status, Pageable pageable);

    Page<FlightJpaEntity> findByAirlineIdAndFlightNumber(UUID airlineId, String flightNumber, Pageable pageable);
}

package com.aircargo.uldservice.domain.repository;

import com.aircargo.uldservice.domain.model.Uld;
import com.aircargo.uldservice.domain.model.UldStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de ULDs. */
public interface UldRepository {

    List<Uld> findAll();

    Page<Uld> findAll(Pageable pageable);

    Optional<Uld> findById(UUID id);

    boolean existsById(UUID id);

    Uld save(Uld uld);

    void deleteById(UUID id);

    List<Uld> findByFlightId(UUID flightId);

    Page<Uld> findByFlightId(UUID flightId, Pageable pageable);

    List<Uld> findByAirlineId(UUID airlineId);

    Page<Uld> findByAirlineId(UUID airlineId, Pageable pageable);

    List<Uld> findByStatus(UldStatus status);

    Optional<Uld> findByUldNumber(String uldNumber);

    List<Uld> findByDispatchedFlightId(UUID dispatchedFlightId);
}

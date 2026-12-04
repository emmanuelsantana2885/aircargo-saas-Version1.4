package com.aircargo.flightservice.domain.repository;

import com.aircargo.flightservice.domain.model.Flight;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FlightRepository {

    List<Flight> findByAirlineId(UUID airlineId);

    List<Flight> findByAirlineIdAndFlightDate(UUID airlineId, LocalDate flightDate);

    List<Flight> findByAirlineIdAndStatus(UUID airlineId, String status);

    List<Flight> findByAirlineIdAndFlightNumber(UUID airlineId, String flightNumber);

    List<Flight> findAll();

    Optional<Flight> findById(UUID id);

    boolean existsById(UUID id);

    void deleteById(UUID id);

    long count();

    Flight save(Flight flight);

    Page<Flight> findByAirlineId(UUID airlineId, Pageable pageable);

    Page<Flight> findByAirlineIdAndFlightDate(UUID airlineId, LocalDate flightDate, Pageable pageable);

    Page<Flight> findByAirlineIdAndStatus(UUID airlineId, String status, Pageable pageable);

    Page<Flight> findByAirlineIdAndFlightNumber(UUID airlineId, String flightNumber, Pageable pageable);

    Page<Flight> findAll(Pageable pageable);
}

package com.aircargo.flightservice.domain.repository;

import com.aircargo.flightservice.domain.model.Airline;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AirlineRepository {

    Airline save(Airline airline);

    Optional<Airline> findById(UUID id);

    Optional<Airline> findByCode(String code);

    List<Airline> findAll();

    boolean existsByCode(String code);

    void deleteById(UUID id);

    long count();
}

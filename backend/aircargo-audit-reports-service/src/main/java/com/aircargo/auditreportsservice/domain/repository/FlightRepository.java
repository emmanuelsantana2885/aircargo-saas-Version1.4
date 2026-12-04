package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.Flight;

import java.util.List;

/** Puerto de persistencia de vuelos. */
public interface FlightRepository {
    List<Flight> findAll();
}

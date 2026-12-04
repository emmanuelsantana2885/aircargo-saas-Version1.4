package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.Airline;

import java.util.List;

/** Puerto de persistencia de aerolíneas. */
public interface AirlineRepository {
    List<Airline> findAll();
}

package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.Uld;

import java.util.List;
import java.util.UUID;

/** Puerto de persistencia de ULDs. */
public interface UldRepository {
    List<Uld> findAll();

    List<Uld> findByFlightId(UUID flightId);
}

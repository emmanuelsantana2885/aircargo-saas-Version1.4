package com.aircargo.uldservice.domain.repository;

import com.aircargo.uldservice.domain.model.UldFlightOperator;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de la snapshot de operadores por (ULD, vuelo). */
public interface UldFlightOperatorRepository {

    Optional<UldFlightOperator> findByUldIdAndFlightId(UUID uldId, UUID flightId);

    List<UldFlightOperator> findByUldIdInAndFlightId(Collection<UUID> uldIds, UUID flightId);

    UldFlightOperator save(UldFlightOperator operator);
}

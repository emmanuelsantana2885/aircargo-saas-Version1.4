package com.aircargo.uldservice.application.port;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Acceso de solo lectura a vuelos y aerolíneas (etiquetas de pallet). */
public interface FlightDirectory {

    Optional<FlightRef> findFlight(UUID flightId);

    Optional<AirlineRef> findAirline(UUID airlineId);

    record FlightRef(UUID id, UUID airlineId, String flightNumber, LocalDate flightDate,
                     String origin, String destination) {
    }

    record AirlineRef(UUID id, String code, String name) {
    }
}

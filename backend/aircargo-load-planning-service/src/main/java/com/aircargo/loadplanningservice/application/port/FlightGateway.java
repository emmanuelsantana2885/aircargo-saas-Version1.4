package com.aircargo.loadplanningservice.application.port;

import com.aircargo.feign.dto.AirlineDTO;
import com.aircargo.feign.dto.FlightDTO;

import java.util.UUID;

/** Acceso de solo lectura/escritura a vuelos y aerolíneas (fuentes externas). */
public interface FlightGateway {

    FlightDTO getFlightById(UUID flightId);

    void updateFlightStatus(UUID flightId, String status);

    AirlineDTO getAirlineById(UUID airlineId);
}
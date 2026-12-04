package com.aircargo.loadplanningservice.application.port;

import java.util.UUID;

/** Publica eventos de dominio relacionados con vuelos. Best-effort. */
public interface FlightEventPublisher {

    void flightDeparted(UUID flightId, String flightNumber, UUID airlineId);
}
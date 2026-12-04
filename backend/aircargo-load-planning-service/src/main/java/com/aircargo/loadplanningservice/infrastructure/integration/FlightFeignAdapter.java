package com.aircargo.loadplanningservice.infrastructure.integration;

import com.aircargo.feign.client.FlightClient;
import com.aircargo.feign.dto.AirlineDTO;
import com.aircargo.feign.dto.FlightDTO;
import com.aircargo.loadplanningservice.application.port.FlightGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Traduce el contrato Feign de flight-service al puerto de aplicación. */
@Component
public class FlightFeignAdapter implements FlightGateway {

    private static final Logger log = LoggerFactory.getLogger(FlightFeignAdapter.class);

    private final FlightClient flightClient;

    public FlightFeignAdapter(FlightClient flightClient) {
        this.flightClient = flightClient;
    }

    @Override
    public FlightDTO getFlightById(UUID flightId) {
        if (flightId == null) return null;
        try {
            return flightClient.getFlightById(flightId);
        } catch (Exception e) {
            log.debug("Vuelo {} no resuelto: {}", flightId, e.getMessage());
            return null;
        }
    }

    @Override
    public void updateFlightStatus(UUID flightId, String status) {
        flightClient.updateFlightStatus(flightId, status);
    }

    @Override
    public AirlineDTO getAirlineById(UUID airlineId) {
        if (airlineId == null) return null;
        try {
            return flightClient.getAirlineById(airlineId);
        } catch (Exception e) {
            log.debug("Aerolínea {} no resuelta: {}", airlineId, e.getMessage());
            return null;
        }
    }
}
package com.aircargo.uldservice.infrastructure.integration;

import com.aircargo.feign.client.FlightClient;
import com.aircargo.feign.dto.AirlineDTO;
import com.aircargo.feign.dto.FlightDTO;
import com.aircargo.uldservice.application.port.FlightDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Traduce el contrato Feign de flight-service al puerto de aplicación. */
@Component
public class FlightFeignAdapter implements FlightDirectory {

    private static final Logger log = LoggerFactory.getLogger(FlightFeignAdapter.class);

    private final FlightClient flightClient;

    public FlightFeignAdapter(FlightClient flightClient) {
        this.flightClient = flightClient;
    }

    @Override
    public Optional<FlightRef> findFlight(UUID flightId) {
        if (flightId == null) return Optional.empty();
        try {
            FlightDTO dto = flightClient.getFlightById(flightId);
            if (dto == null) return Optional.empty();
            return Optional.of(new FlightRef(dto.getId(), dto.getAirlineId(), dto.getFlightNumber(),
                    dto.getFlightDate(), dto.getOrigin(), dto.getDestination()));
        } catch (Exception e) {
            log.debug("Vuelo {} no resuelto: {}", flightId, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<AirlineRef> findAirline(UUID airlineId) {
        if (airlineId == null) return Optional.empty();
        try {
            AirlineDTO dto = flightClient.getAirlineById(airlineId);
            if (dto == null) return Optional.empty();
            return Optional.of(new AirlineRef(dto.getId(), dto.getCode(), dto.getName()));
        } catch (Exception e) {
            log.debug("Aerolínea {} no resuelta: {}", airlineId, e.getMessage());
            return Optional.empty();
        }
    }
}

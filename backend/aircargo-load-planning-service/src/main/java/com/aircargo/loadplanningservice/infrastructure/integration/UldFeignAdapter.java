package com.aircargo.loadplanningservice.infrastructure.integration;

import com.aircargo.feign.client.UldClient;
import com.aircargo.feign.dto.UldAwbDTO;
import com.aircargo.feign.dto.UldDTO;
import com.aircargo.loadplanningservice.application.port.UldGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Traduce el contrato Feign de uld-service al puerto de aplicación. */
@Component
public class UldFeignAdapter implements UldGateway {

    private static final Logger log = LoggerFactory.getLogger(UldFeignAdapter.class);

    private final UldClient uldClient;

    public UldFeignAdapter(UldClient uldClient) {
        this.uldClient = uldClient;
    }

    @Override
    public List<UldDTO> getUlds(UUID airlineId, UUID flightId) {
        try {
            List<UldDTO> result = uldClient.getUlds(airlineId, flightId);
            return result != null ? result : List.of();
        } catch (Exception e) {
            log.debug("ULDs no resueltos (airline={}, flight={}): {}", airlineId, flightId, e.getMessage());
            return List.of();
        }
    }

    @Override
    public List<UldAwbDTO> getUldAwbs(UUID uldId, UUID mawbId) {
        try {
            List<UldAwbDTO> result = uldClient.getUldAwbs(uldId, mawbId);
            return result != null ? result : List.of();
        } catch (Exception e) {
            log.debug("ULD-AWBs no resueltos (uld={}, mawb={}): {}", uldId, mawbId, e.getMessage());
            return List.of();
        }
    }

    @Override
    public UldDTO createUld(UldDTO dto) {
        return uldClient.createUld(dto);
    }

    @Override
    public Map<String, Object> dispatchFlight(UUID flightId) {
        return uldClient.dispatchFlight(flightId);
    }

    @Override
    public Map<String, Object> recoverFlight(UUID flightId) {
        return uldClient.recoverFlight(flightId);
    }
}
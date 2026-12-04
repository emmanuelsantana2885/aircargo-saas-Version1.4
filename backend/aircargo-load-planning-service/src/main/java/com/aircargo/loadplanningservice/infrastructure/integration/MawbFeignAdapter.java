package com.aircargo.loadplanningservice.infrastructure.integration;

import com.aircargo.feign.client.MawbClient;
import com.aircargo.feign.dto.MawbDTO;
import com.aircargo.loadplanningservice.application.port.MawbGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Traduce el contrato Feign de mawb-service al puerto de aplicación. */
@Component
public class MawbFeignAdapter implements MawbGateway {

    private static final Logger log = LoggerFactory.getLogger(MawbFeignAdapter.class);

    private final MawbClient mawbClient;

    public MawbFeignAdapter(MawbClient mawbClient) {
        this.mawbClient = mawbClient;
    }

    @Override
    public MawbDTO getMawbById(UUID mawbId) {
        if (mawbId == null) return null;
        try {
            return mawbClient.getMawbById(mawbId);
        } catch (Exception e) {
            log.debug("MAWB {} no resuelta: {}", mawbId, e.getMessage());
            return null;
        }
    }

    @Override
    public List<MawbDTO> getMawbsByFlight(UUID flightId) {
        if (flightId == null) return List.of();
        try {
            List<MawbDTO> result = mawbClient.getMawbsByFlight(flightId);
            return result != null ? result : List.of();
        } catch (Exception e) {
            log.debug("MAWBs de vuelo {} no resueltos: {}", flightId, e.getMessage());
            return List.of();
        }
    }

    @Override
    public MawbDTO getMawbByAwbNumber(String awbNumber) {
        if (awbNumber == null || awbNumber.isBlank()) return null;
        try {
            return mawbClient.getMawbByAwbNumber(awbNumber);
        } catch (Exception e) {
            log.debug("MAWB {} no resuelta: {}", awbNumber, e.getMessage());
            return null;
        }
    }

    @Override
    public void updateMawbStatus(UUID mawbId, String status) {
        mawbClient.updateMawbStatus(mawbId, status);
    }
}
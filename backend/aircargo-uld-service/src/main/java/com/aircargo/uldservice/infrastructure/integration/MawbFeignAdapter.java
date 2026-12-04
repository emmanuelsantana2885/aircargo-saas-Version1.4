package com.aircargo.uldservice.infrastructure.integration;

import com.aircargo.feign.client.MawbClient;
import com.aircargo.feign.dto.HawbDTO;
import com.aircargo.feign.dto.MawbDTO;
import com.aircargo.uldservice.application.port.MawbGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;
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
    public Optional<MawbRef> findByAwbNumber(String awbNumber) {
        if (awbNumber == null || awbNumber.isBlank()) return Optional.empty();
        try {
            return Optional.ofNullable(mawbClient.getMawbByAwbNumber(awbNumber)).map(MawbFeignAdapter::toRef);
        } catch (Exception e) {
            log.debug("MAWB {} no resuelta: {}", awbNumber, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<MawbRef> findById(UUID mawbId) {
        if (mawbId == null) return Optional.empty();
        try {
            return Optional.ofNullable(mawbClient.getMawbById(mawbId)).map(MawbFeignAdapter::toRef);
        } catch (Exception e) {
            log.debug("MAWB {} no resuelta: {}", mawbId, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<HawbRef> findByHawbNumber(String hawbNumber) {
        if (hawbNumber == null || hawbNumber.isBlank()) return Optional.empty();
        try {
            HawbDTO hawb = mawbClient.getHawbByNumber(hawbNumber);
            if (hawb == null) return Optional.empty();
            return Optional.of(new HawbRef(hawb.getId(), hawb.getMawbId(), hawb.getHawbNumber()));
        } catch (Exception e) {
            log.debug("HAWB {} no resuelta: {}", hawbNumber, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void updateStatus(UUID mawbId, String status) {
        mawbClient.updateMawbStatus(mawbId, status);
    }

    private static MawbRef toRef(MawbDTO dto) {
        return new MawbRef(dto.getId(), dto.getAwbNumber(), dto.getShipperName(), dto.getConsigneeName(),
                dto.getCommodityType(), dto.getDestination(), dto.getPieces(), dto.getStatus());
    }
}

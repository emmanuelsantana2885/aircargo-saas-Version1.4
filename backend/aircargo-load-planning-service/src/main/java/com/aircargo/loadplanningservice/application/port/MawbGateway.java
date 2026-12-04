package com.aircargo.loadplanningservice.application.port;

import com.aircargo.feign.dto.MawbDTO;

import java.util.List;
import java.util.UUID;

/** Acceso a MAWBs como fuente de verdad externa. */
public interface MawbGateway {

    MawbDTO getMawbById(UUID mawbId);

    List<MawbDTO> getMawbsByFlight(UUID flightId);

    MawbDTO getMawbByAwbNumber(String awbNumber);

    void updateMawbStatus(UUID mawbId, String status);
}
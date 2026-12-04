package com.aircargo.loadplanningservice.application.port;

import com.aircargo.feign.dto.UldAwbDTO;
import com.aircargo.feign.dto.UldDTO;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Acceso a ULDs como fuente de verdad externa. */
public interface UldGateway {

    List<UldDTO> getUlds(UUID airlineId, UUID flightId);

    List<UldAwbDTO> getUldAwbs(UUID uldId, UUID mawbId);

    UldDTO createUld(UldDTO dto);

    Map<String, Object> dispatchFlight(UUID flightId);

    Map<String, Object> recoverFlight(UUID flightId);
}
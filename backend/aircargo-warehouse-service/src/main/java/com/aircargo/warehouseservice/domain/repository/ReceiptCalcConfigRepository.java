package com.aircargo.warehouseservice.domain.repository;

import com.aircargo.warehouseservice.domain.model.ReceiptCalcConfig;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de los perfiles de cálculo por aerolínea (airlineId nulo = perfil global). */
public interface ReceiptCalcConfigRepository {

    ReceiptCalcConfig save(ReceiptCalcConfig config);

    Optional<ReceiptCalcConfig> findTopByAirlineId(UUID airlineId);

    Optional<ReceiptCalcConfig> findTopByAirlineIdIsNull();

    List<ReceiptCalcConfig> findAllByOrderByAirlineIdAscIdAsc();

    void deleteByAirlineId(UUID airlineId);
}

package com.aircargo.warehouseservice.application.usecase;

import com.aircargo.warehouseservice.application.dto.ReceiptCalcConfigDTO;
import com.aircargo.warehouseservice.application.service.CalcParamsResolver;
import com.aircargo.warehouseservice.domain.calc.CalcParams;
import com.aircargo.warehouseservice.domain.model.ChargeableMethod;
import com.aircargo.warehouseservice.domain.model.ReceiptCalcConfig;
import com.aircargo.warehouseservice.domain.repository.ReceiptCalcConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Perfiles de cálculo de peso cobrable: global (airlineId nulo) y por aerolínea. */
public class ReceiptCalcConfigUseCase {

    private static final Logger log = LoggerFactory.getLogger(ReceiptCalcConfigUseCase.class);

    private final ReceiptCalcConfigRepository repository;
    private final CalcParamsResolver resolver;

    public ReceiptCalcConfigUseCase(ReceiptCalcConfigRepository repository, CalcParamsResolver resolver) {
        this.repository = repository;
        this.resolver = resolver;
    }

    @Transactional(readOnly = true)
    public List<ReceiptCalcConfigDTO> getAll() {
        return repository.findAllByOrderByAirlineIdAscIdAsc().stream()
                .map(ReceiptCalcConfigDTO::fromDomain)
                .toList();
    }

    @Transactional(readOnly = true)
    public CalcParams resolve(UUID airlineId) {
        return resolver.resolveProfile(airlineId);
    }

    @Transactional(readOnly = true)
    public ReceiptCalcConfigDTO getDefault() {
        return ReceiptCalcConfigDTO.fromDomain(defaultConfig());
    }

    @Transactional
    public ReceiptCalcConfigDTO saveDefault(ReceiptCalcConfigDTO dto) {
        ReceiptCalcConfig config = repository.findTopByAirlineIdIsNull()
                .orElseGet(ReceiptCalcConfig::new);
        dto.applyTo(config);
        ReceiptCalcConfig saved = repository.save(config);
        log.info("Receipt calc default config saved (dimDom={}, dimIntl={}, method={})",
                saved.getDimFactorDom(), saved.getDimFactorIntl(), saved.getChargeableMethod());
        return ReceiptCalcConfigDTO.fromDomain(saved);
    }

    @Transactional(readOnly = true)
    public ReceiptCalcConfigDTO getByAirline(UUID airlineId) {
        if (airlineId == null) throw new IllegalArgumentException("El airlineId es obligatorio");
        return ReceiptCalcConfigDTO.fromDomain(configForAirline(airlineId));
    }

    @Transactional
    public ReceiptCalcConfigDTO saveForAirline(UUID airlineId, ReceiptCalcConfigDTO dto) {
        if (airlineId == null) throw new IllegalArgumentException("El airlineId es obligatorio");
        ReceiptCalcConfig config = repository.findTopByAirlineId(airlineId).orElseGet(ReceiptCalcConfig::new);
        config.setAirlineId(airlineId);
        dto.applyTo(config);
        ReceiptCalcConfig saved = repository.save(config);
        log.info("Receipt calc config saved for airline {} (dimDom={}, dimIntl={}, method={})",
                airlineId, saved.getDimFactorDom(), saved.getDimFactorIntl(), saved.getChargeableMethod());
        return ReceiptCalcConfigDTO.fromDomain(saved);
    }

    @Transactional
    public void deleteForAirline(UUID airlineId) {
        if (airlineId == null) throw new IllegalArgumentException("El airlineId es obligatorio");
        repository.deleteByAirlineId(airlineId);
        log.info("Receipt calc config deleted for airline {}", airlineId);
    }

    private ReceiptCalcConfig defaultConfig() {
        return repository.findTopByAirlineIdIsNull().orElseGet(() -> {
            ReceiptCalcConfig config = new ReceiptCalcConfig();
            config.setChargeableMethod(ChargeableMethod.MAX);
            config.setDimFactorDom(CalcParams.DEFAULT_DIM_FACTOR_DOM);
            config.setDimFactorIntl(CalcParams.DEFAULT_DIM_FACTOR_INTL);
            config.setRoundUpKg(BigDecimal.ZERO);
            config.setRoundUpLbs(BigDecimal.ZERO);
            config.setMinChargeableKg(BigDecimal.ZERO);
            config.setMinChargeableLbs(BigDecimal.ZERO);
            return config;
        });
    }

    private ReceiptCalcConfig configForAirline(UUID airlineId) {
        return repository.findTopByAirlineId(airlineId)
                .orElseThrow(() -> new IllegalArgumentException("No existe configuración de cálculo para la aerolínea " + airlineId));
    }
}

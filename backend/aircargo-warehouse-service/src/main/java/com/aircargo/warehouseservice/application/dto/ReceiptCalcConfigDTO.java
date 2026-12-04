package com.aircargo.warehouseservice.application.dto;

import com.aircargo.warehouseservice.domain.calc.CalcParams;
import com.aircargo.warehouseservice.domain.model.ChargeableMethod;
import com.aircargo.warehouseservice.domain.model.ReceiptCalcConfig;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class ReceiptCalcConfigDTO {

    private UUID id;
    private UUID airlineId;
    private String chargeableMethod;

    // 0/null means "use the built-in default factor" (see applyTo), so only reject negatives.
    @PositiveOrZero
    private Integer dimFactorDom;
    @PositiveOrZero
    private Integer dimFactorIntl;
    @PositiveOrZero
    private BigDecimal roundUpKg;
    @PositiveOrZero
    private BigDecimal roundUpLbs;
    @PositiveOrZero
    private BigDecimal minChargeableKg;
    @PositiveOrZero
    private BigDecimal minChargeableLbs;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAirlineId() { return airlineId; }
    public void setAirlineId(UUID airlineId) { this.airlineId = airlineId; }
    public String getChargeableMethod() { return chargeableMethod; }
    public void setChargeableMethod(String chargeableMethod) { this.chargeableMethod = chargeableMethod; }
    public Integer getDimFactorDom() { return dimFactorDom; }
    public void setDimFactorDom(Integer dimFactorDom) { this.dimFactorDom = dimFactorDom; }
    public Integer getDimFactorIntl() { return dimFactorIntl; }
    public void setDimFactorIntl(Integer dimFactorIntl) { this.dimFactorIntl = dimFactorIntl; }
    public BigDecimal getRoundUpKg() { return roundUpKg; }
    public void setRoundUpKg(BigDecimal roundUpKg) { this.roundUpKg = roundUpKg; }
    public BigDecimal getRoundUpLbs() { return roundUpLbs; }
    public void setRoundUpLbs(BigDecimal roundUpLbs) { this.roundUpLbs = roundUpLbs; }
    public BigDecimal getMinChargeableKg() { return minChargeableKg; }
    public void setMinChargeableKg(BigDecimal minChargeableKg) { this.minChargeableKg = minChargeableKg; }
    public BigDecimal getMinChargeableLbs() { return minChargeableLbs; }
    public void setMinChargeableLbs(BigDecimal minChargeableLbs) { this.minChargeableLbs = minChargeableLbs; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static ReceiptCalcConfigDTO fromDomain(ReceiptCalcConfig config) {
        if (config == null) return null;
        ReceiptCalcConfigDTO dto = new ReceiptCalcConfigDTO();
        dto.setId(config.getId());
        dto.setAirlineId(config.getAirlineId());
        dto.setChargeableMethod(config.getChargeableMethod() != null ? config.getChargeableMethod().name() : null);
        dto.setDimFactorDom(config.getDimFactorDom());
        dto.setDimFactorIntl(config.getDimFactorIntl());
        dto.setRoundUpKg(config.getRoundUpKg());
        dto.setRoundUpLbs(config.getRoundUpLbs());
        dto.setMinChargeableKg(config.getMinChargeableKg());
        dto.setMinChargeableLbs(config.getMinChargeableLbs());
        dto.setCreatedAt(config.getCreatedAt());
        dto.setUpdatedAt(config.getUpdatedAt());
        return dto;
    }

    public void applyTo(ReceiptCalcConfig config) {
        config.setChargeableMethod(ChargeableMethod.lookup(chargeableMethod));
        config.setDimFactorDom(dimFactorDom != null && dimFactorDom > 0 ? dimFactorDom : CalcParams.DEFAULT_DIM_FACTOR_DOM);
        config.setDimFactorIntl(dimFactorIntl != null && dimFactorIntl > 0 ? dimFactorIntl : CalcParams.DEFAULT_DIM_FACTOR_INTL);
        config.setRoundUpKg(roundUpKg != null ? roundUpKg : BigDecimal.ZERO);
        config.setRoundUpLbs(roundUpLbs != null ? roundUpLbs : BigDecimal.ZERO);
        config.setMinChargeableKg(minChargeableKg != null ? minChargeableKg : BigDecimal.ZERO);
        config.setMinChargeableLbs(minChargeableLbs != null ? minChargeableLbs : BigDecimal.ZERO);
    }
}
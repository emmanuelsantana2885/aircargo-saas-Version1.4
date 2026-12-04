package com.aircargo.warehouseservice.domain.model;

import com.aircargo.warehouseservice.domain.model.ChargeableMethod;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Perfil de cálculo de recibos por aerolínea. airlineId {@code null} = perfil global por defecto.
 */
public class ReceiptCalcConfig {

    private UUID id;

    private UUID airlineId;

    private ChargeableMethod chargeableMethod;

    private Integer dimFactorDom;

    private Integer dimFactorIntl;

    private BigDecimal roundUpKg;

    private BigDecimal roundUpLbs;

    private BigDecimal minChargeableKg;

    private BigDecimal minChargeableLbs;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAirlineId() { return airlineId; }
    public void setAirlineId(UUID airlineId) { this.airlineId = airlineId; }
    public ChargeableMethod getChargeableMethod() { return chargeableMethod; }
    public void setChargeableMethod(ChargeableMethod chargeableMethod) { this.chargeableMethod = chargeableMethod; }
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
}
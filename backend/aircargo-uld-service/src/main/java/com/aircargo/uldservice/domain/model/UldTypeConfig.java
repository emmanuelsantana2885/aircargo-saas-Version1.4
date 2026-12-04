package com.aircargo.uldservice.domain.model;


import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class UldTypeConfig {

    private UUID id;

    private UUID airlineId;

    private String uldType;

    private BigDecimal defaultTareLbs;

    private BigDecimal maxGrossLbs;

    private String notes;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public UldTypeConfig() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAirlineId() { return airlineId; }
    public void setAirlineId(UUID airlineId) { this.airlineId = airlineId; }
    public String getUldType() { return uldType; }
    public void setUldType(String uldType) { this.uldType = uldType == null ? null : uldType.trim().toUpperCase(); }
    public BigDecimal getDefaultTareLbs() { return defaultTareLbs; }
    public void setDefaultTareLbs(BigDecimal defaultTareLbs) { this.defaultTareLbs = defaultTareLbs; }
    public BigDecimal getMaxGrossLbs() { return maxGrossLbs; }
    public void setMaxGrossLbs(BigDecimal maxGrossLbs) { this.maxGrossLbs = maxGrossLbs; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}

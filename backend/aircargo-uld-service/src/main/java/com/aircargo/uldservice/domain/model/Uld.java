package com.aircargo.uldservice.domain.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class Uld {

    private UUID id;

    /**
     * Bloqueo optimista: si otro operador guardó este ULD entre la lectura y la
     * escritura, la transacción falla (409) en vez de sobrescribir su trabajo.
     */
    private Long version;

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    private UUID airlineId;

    private UUID flightId;

    private String uldNumber;

    private String uldType;

    private String position;

    private String config;

    private String sealNumber;

    private BigDecimal tareLbs = BigDecimal.ZERO;

    private String tareNotes;

    private BigDecimal grossWeightLbs = BigDecimal.ZERO;

    private BigDecimal netWeightLbs;

    private BigDecimal tareKg;

    private BigDecimal grossWeightKg;

    private BigDecimal netWeightKg;

    private UldStatus status = UldStatus.OPEN;

    private OffsetDateTime builtAt;

    private OffsetDateTime loadedAt;

    private String notes;

    private String destination;

    private String loadedBy;

    private String weighedBy;

    private String confirmedWith;

    private OffsetDateTime completedAt;

    /** Vuelo del que el ULD fue liberado al despachar (snapshot de recuperación). */
    private UUID dispatchedFlightId;

    /** Estado del ULD antes del despacho; se restaura al recuperar el load planning. */
    private String statusBeforeDispatch;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public Uld() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAirlineId() { return airlineId; }
    public void setAirlineId(UUID airlineId) { this.airlineId = airlineId; }
    public UUID getFlightId() { return flightId; }
    public void setFlightId(UUID flightId) { this.flightId = flightId; }
    public String getUldNumber() { return uldNumber; }
    public void setUldNumber(String uldNumber) { this.uldNumber = uldNumber; }
    public String getUldType() { return uldType; }
    public void setUldType(String uldType) { this.uldType = uldType == null ? null : uldType.trim().toUpperCase(); }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public String getConfig() { return config; }
    public void setConfig(String config) { this.config = config; }
    public String getSealNumber() { return sealNumber; }
    public void setSealNumber(String sealNumber) { this.sealNumber = sealNumber; }
    public BigDecimal getTareLbs() { return tareLbs; }
    public void setTareLbs(BigDecimal tareLbs) { this.tareLbs = tareLbs; }
    public String getTareNotes() { return tareNotes; }
    public void setTareNotes(String tareNotes) { this.tareNotes = tareNotes; }
    public BigDecimal getGrossWeightLbs() { return grossWeightLbs; }
    public void setGrossWeightLbs(BigDecimal grossWeightLbs) { this.grossWeightLbs = grossWeightLbs; }
    public BigDecimal getNetWeightLbs() { return netWeightLbs; }
    public void setNetWeightLbs(BigDecimal netWeightLbs) { this.netWeightLbs = netWeightLbs; }
    public BigDecimal getTareKg() { return tareKg; }
    public void setTareKg(BigDecimal tareKg) { this.tareKg = tareKg; }
    public BigDecimal getGrossWeightKg() { return grossWeightKg; }
    public void setGrossWeightKg(BigDecimal grossWeightKg) { this.grossWeightKg = grossWeightKg; }
    public BigDecimal getNetWeightKg() { return netWeightKg; }
    public void setNetWeightKg(BigDecimal netWeightKg) { this.netWeightKg = netWeightKg; }
    public UldStatus getStatus() { return status; }
    public void setStatus(UldStatus status) { this.status = status; }
    public OffsetDateTime getBuiltAt() { return builtAt; }
    public void setBuiltAt(OffsetDateTime builtAt) { this.builtAt = builtAt; }
    public OffsetDateTime getLoadedAt() { return loadedAt; }
    public void setLoadedAt(OffsetDateTime loadedAt) { this.loadedAt = loadedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public String getLoadedBy() { return loadedBy; }
    public void setLoadedBy(String loadedBy) { this.loadedBy = loadedBy; }
    public String getWeighedBy() { return weighedBy; }
    public void setWeighedBy(String weighedBy) { this.weighedBy = weighedBy; }
    public String getConfirmedWith() { return confirmedWith; }
    public void setConfirmedWith(String confirmedWith) { this.confirmedWith = confirmedWith; }
    public OffsetDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(OffsetDateTime completedAt) { this.completedAt = completedAt; }
    public UUID getDispatchedFlightId() { return dispatchedFlightId; }
    public void setDispatchedFlightId(UUID dispatchedFlightId) { this.dispatchedFlightId = dispatchedFlightId; }
    public String getStatusBeforeDispatch() { return statusBeforeDispatch; }
    public void setStatusBeforeDispatch(String statusBeforeDispatch) { this.statusBeforeDispatch = statusBeforeDispatch; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}

package com.aircargo.uldservice.domain.model;


import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Operador por (ULD, vuelo): cada vuelo en el que se usa un ULD conserva su propia
 * snapshot de Loaded By / Weighed By / Confirmed With, independiente de la asignación
 * actual del ULD. Las columnas de uld se mantienen como estado corriente.
 */
public class UldFlightOperator {

    private UUID id;

    private UUID uldId;

    private UUID flightId;

    private String loadedBy;

    private String weighedBy;

    private String confirmedWith;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public UldFlightOperator() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUldId() { return uldId; }
    public void setUldId(UUID uldId) { this.uldId = uldId; }
    public UUID getFlightId() { return flightId; }
    public void setFlightId(UUID flightId) { this.flightId = flightId; }
    public String getLoadedBy() { return loadedBy; }
    public void setLoadedBy(String loadedBy) { this.loadedBy = loadedBy; }
    public String getWeighedBy() { return weighedBy; }
    public void setWeighedBy(String weighedBy) { this.weighedBy = weighedBy; }
    public String getConfirmedWith() { return confirmedWith; }
    public void setConfirmedWith(String confirmedWith) { this.confirmedWith = confirmedWith; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
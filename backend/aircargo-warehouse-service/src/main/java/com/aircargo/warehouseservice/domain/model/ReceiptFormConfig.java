package com.aircargo.warehouseservice.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Global receipt-form settings. One row: which reserved dock fields
 * (seal number, dock bay) are enabled for capture.
 */
public class ReceiptFormConfig {

    private UUID id;

    private Boolean sealNumberEnabled = false;

    private Boolean dockBayEnabled = false;

    private UUID updatedBy;

    private OffsetDateTime updatedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Boolean getSealNumberEnabled() { return sealNumberEnabled; }
    public void setSealNumberEnabled(Boolean sealNumberEnabled) { this.sealNumberEnabled = sealNumberEnabled; }
    public Boolean getDockBayEnabled() { return dockBayEnabled; }
    public void setDockBayEnabled(Boolean dockBayEnabled) { this.dockBayEnabled = dockBayEnabled; }
    public UUID getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(UUID updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
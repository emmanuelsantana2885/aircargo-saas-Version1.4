package com.aircargo.warehouseservice.application.dto;

import com.aircargo.warehouseservice.domain.model.ReceiptFormConfig;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Receipt-form settings exposed to the UI (which reserved fields can be captured). */
public class ReceiptFormConfigDTO {

    private UUID updatedBy;
    private OffsetDateTime updatedAt;
    // Null means "not sent" on a PUT so each function can be toggled on its own
    // without wiping the other flags; the GET always fills both explicitly.
    private Boolean sealNumberEnabled;
    private Boolean dockBayEnabled;

    public static ReceiptFormConfigDTO fromDomain(ReceiptFormConfig config) {
        ReceiptFormConfigDTO dto = new ReceiptFormConfigDTO();
        if (config == null) return dto;
        dto.setSealNumberEnabled(Boolean.TRUE.equals(config.getSealNumberEnabled()));
        dto.setDockBayEnabled(Boolean.TRUE.equals(config.getDockBayEnabled()));
        dto.setUpdatedBy(config.getUpdatedBy());
        dto.setUpdatedAt(config.getUpdatedAt());
        return dto;
    }

    public UUID getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(UUID updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Boolean getSealNumberEnabled() { return sealNumberEnabled; }
    public void setSealNumberEnabled(Boolean sealNumberEnabled) { this.sealNumberEnabled = sealNumberEnabled; }
    public Boolean getDockBayEnabled() { return dockBayEnabled; }
    public void setDockBayEnabled(Boolean dockBayEnabled) { this.dockBayEnabled = dockBayEnabled; }
}

package com.aircargo.authservice.application.dto;

import com.aircargo.authservice.domain.model.MfaPolicy;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * DTO de MfaPolicy para transferir datos entre la capa de aplicación y los adaptadores.
 */
public class MfaPolicyDTO {

    private Integer id;
    private Boolean mandatory;
    private Boolean resetOnStartup;
    private Integer maxAgeDays;
    private OffsetDateTime lastResetAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public MfaPolicyDTO() {}

    public MfaPolicyDTO(Integer id, Boolean mandatory, Boolean resetOnStartup,
                        Integer maxAgeDays, OffsetDateTime lastResetAt) {
        this.id = id;
        this.mandatory = mandatory;
        this.resetOnStartup = resetOnStartup;
        this.maxAgeDays = maxAgeDays;
        this.lastResetAt = lastResetAt;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Boolean getMandatory() { return mandatory; }
    public void setMandatory(Boolean mandatory) { this.mandatory = mandatory; }

    public Boolean getResetOnStartup() { return resetOnStartup; }
    public void setResetOnStartup(Boolean resetOnStartup) { this.resetOnStartup = resetOnStartup; }

    public Integer getMaxAgeDays() { return maxAgeDays; }
    public void setMaxAgeDays(Integer maxAgeDays) { this.maxAgeDays = maxAgeDays; }

    public OffsetDateTime getLastResetAt() { return lastResetAt; }
    public void setLastResetAt(OffsetDateTime lastResetAt) { this.lastResetAt = lastResetAt; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}

package com.aircargo.authservice.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

public class MfaPolicy {

    private Integer id;
    private Boolean mandatory;
    private Boolean resetOnStartup;
    private Integer maxAgeDays;
    private OffsetDateTime lastResetAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public MfaPolicy() {}

    public MfaPolicy(Integer id, Boolean mandatory, Boolean resetOnStartup, Integer maxAgeDays, OffsetDateTime lastResetAt) {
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MfaPolicy that = (MfaPolicy) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

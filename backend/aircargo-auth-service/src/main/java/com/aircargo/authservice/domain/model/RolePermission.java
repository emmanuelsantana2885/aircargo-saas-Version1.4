package com.aircargo.authservice.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Permiso de una vista para un rol (tabla {@code role_permission}).
 * Modelo de dominio sin anotaciones de framework.
 */
public class RolePermission {

    private UUID id;
    private String role;
    private UUID viewPermissionId;
    private Boolean canAccess;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public RolePermission() {}

    public RolePermission(UUID id, String role, UUID viewPermissionId, Boolean canAccess) {
        this.id = id;
        this.role = role;
        this.viewPermissionId = viewPermissionId;
        this.canAccess = canAccess;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public UUID getViewPermissionId() { return viewPermissionId; }
    public void setViewPermissionId(UUID viewPermissionId) { this.viewPermissionId = viewPermissionId; }
    public Boolean getCanAccess() { return canAccess; }
    public void setCanAccess(Boolean canAccess) { this.canAccess = canAccess; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public boolean isGranted() { return Boolean.TRUE.equals(canAccess); }
}

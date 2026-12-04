package com.aircargo.authservice.domain.model;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entidad de dominio AppUser.
 * Representa un usuario del sistema con sus credenciales, roles y permisos.
 * Sin anotaciones de infraestructura (JPA, Spring, Lombok) para mantener el
 * dominio independiente de frameworks.
 */
public class AppUser {

    private UUID id;
    private UUID airlineId;
    private UUID supabaseUid;
    private String email;
    private String fullName;
    private UserRole role;
    private String passwordHash;
    private String mfaSecret;
    private Boolean mfaEnabled = false;
    private Boolean mfaLocked = false;
    private OffsetDateTime mfaEnrolledAt;
    private Boolean mustChangePassword = false;
    private Boolean isActive = true;
    private Boolean blocked = false;
    private Integer failedLoginAttempts = 0;
    private Integer mfaFailedAttempts = 0;
    private OffsetDateTime lockedUntil;
    private Set<UUID> siteIds;
    private OffsetDateTime lastLogin;
    private OffsetDateTime tokensValidFrom;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public AppUser() {
        this.siteIds = new HashSet<>();
    }

    public AppUser(UUID id, UUID airlineId, String email, String fullName, UserRole role) {
        this.id = id;
        this.airlineId = airlineId;
        this.email = email;
        this.fullName = fullName;
        this.role = role != null ? role : UserRole.WAREHOUSE_ASSISTANT;
        this.siteIds = new HashSet<>();
        this.mfaEnabled = false;
        this.mfaLocked = false;
        this.mustChangePassword = true;
        this.isActive = true;
        this.blocked = false;
        this.failedLoginAttempts = 0;
        this.mfaFailedAttempts = 0;
    }

    // Getters y Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getAirlineId() { return airlineId; }
    public void setAirlineId(UUID airlineId) { this.airlineId = airlineId; }

    public UUID getSupabaseUid() { return supabaseUid; }
    public void setSupabaseUid(UUID supabaseUid) { this.supabaseUid = supabaseUid; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getMfaSecret() { return mfaSecret; }
    public void setMfaSecret(String mfaSecret) { this.mfaSecret = mfaSecret; }

    public Boolean getMfaEnabled() { return mfaEnabled; }
    public void setMfaEnabled(Boolean mfaEnabled) { this.mfaEnabled = mfaEnabled; }

    public Boolean getMfaLocked() { return mfaLocked; }
    public void setMfaLocked(Boolean mfaLocked) { this.mfaLocked = mfaLocked; }

    public OffsetDateTime getMfaEnrolledAt() { return mfaEnrolledAt; }
    public void setMfaEnrolledAt(OffsetDateTime mfaEnrolledAt) { this.mfaEnrolledAt = mfaEnrolledAt; }

    public Boolean getMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(Boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public Boolean getBlocked() { return blocked; }
    public void setBlocked(Boolean blocked) { this.blocked = blocked; }

    public Integer getFailedLoginAttempts() { return failedLoginAttempts; }
    public void setFailedLoginAttempts(Integer failedLoginAttempts) { this.failedLoginAttempts = failedLoginAttempts; }

    public Integer getMfaFailedAttempts() { return mfaFailedAttempts; }
    public void setMfaFailedAttempts(Integer mfaFailedAttempts) { this.mfaFailedAttempts = mfaFailedAttempts; }

    public OffsetDateTime getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(OffsetDateTime lockedUntil) { this.lockedUntil = lockedUntil; }

    public Set<UUID> getSiteIds() { return siteIds != null ? siteIds : new HashSet<>(); }
    public void setSiteIds(Set<UUID> siteIds) { this.siteIds = siteIds != null ? siteIds : new HashSet<>(); }

    public OffsetDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(OffsetDateTime lastLogin) { this.lastLogin = lastLogin; }

    public OffsetDateTime getTokensValidFrom() { return tokensValidFrom; }
    public void setTokensValidFrom(OffsetDateTime tokensValidFrom) { this.tokensValidFrom = tokensValidFrom; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    // Métodos de dominio (reglas de negocio)

    public boolean isActiveUser() {
        return Boolean.TRUE.equals(isActive) && !Boolean.TRUE.equals(blocked);
    }

    public boolean isMfaEnabled() {
        return Boolean.TRUE.equals(mfaEnabled);
    }

    public boolean isMfaLocked() {
        return Boolean.TRUE.equals(mfaLocked);
    }

    public boolean isMustChangePassword() {
        return Boolean.TRUE.equals(mustChangePassword);
    }

    public boolean isSuperUser() {
        return UserRole.SUPER_USER.equals(role);
    }

    public boolean isAdmin() {
        return UserRole.ADMIN.equals(role) || UserRole.SUPER_USER.equals(role);
    }

    public void incrementFailedLoginAttempts() {
        this.failedLoginAttempts = (this.failedLoginAttempts == null ? 0 : this.failedLoginAttempts) + 1;
    }

    public void resetFailedLoginAttempts() {
        this.failedLoginAttempts = 0;
    }

    public void incrementMfaFailedAttempts() {
        this.mfaFailedAttempts = (this.mfaFailedAttempts == null ? 0 : this.mfaFailedAttempts) + 1;
    }

    public void resetMfaFailedAttempts() {
        this.mfaFailedAttempts = 0;
    }

    public boolean addSiteId(UUID siteId) {
        return this.siteIds.add(siteId);
    }

    public boolean removeSiteId(UUID siteId) {
        return this.siteIds.remove(siteId);
    }

    public boolean hasSiteId(UUID siteId) {
        return this.siteIds.contains(siteId);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AppUser appUser = (AppUser) o;
        return Objects.equals(id, appUser.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

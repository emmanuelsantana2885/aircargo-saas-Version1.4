package com.aircargo.authservice.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Sesión emitida (una fila por refresh token, guardada solo como hash).
 * Modelo de dominio sin anotaciones de framework.
 */
public class AuthSession {

    private UUID id;
    private UUID userId;
    private String tokenHash;
    private OffsetDateTime issuedAt;
    private OffsetDateTime expiresAt;
    private OffsetDateTime rotatedAt;
    private String replacedBy;
    private Boolean graceUsed = false;
    private Boolean revoked = false;
    private String createdBy = "LOGIN";
    private String ipAddress;
    private String userAgent;
    private OffsetDateTime createdAt;

    public AuthSession() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public OffsetDateTime getIssuedAt() { return issuedAt; }
    public void setIssuedAt(OffsetDateTime issuedAt) { this.issuedAt = issuedAt; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(OffsetDateTime expiresAt) { this.expiresAt = expiresAt; }
    public OffsetDateTime getRotatedAt() { return rotatedAt; }
    public void setRotatedAt(OffsetDateTime rotatedAt) { this.rotatedAt = rotatedAt; }
    public String getReplacedBy() { return replacedBy; }
    public void setReplacedBy(String replacedBy) { this.replacedBy = replacedBy; }
    public Boolean getGraceUsed() { return graceUsed; }
    public void setGraceUsed(Boolean graceUsed) { this.graceUsed = graceUsed; }
    public Boolean getRevoked() { return revoked; }
    public void setRevoked(Boolean revoked) { this.revoked = revoked; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    /** Un token ya rotado o revocado no puede volver a refrescar. */
    public boolean isUsable() {
        return !Boolean.TRUE.equals(revoked) && rotatedAt == null;
    }
}

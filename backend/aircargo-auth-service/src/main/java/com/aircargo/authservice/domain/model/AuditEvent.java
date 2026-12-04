package com.aircargo.authservice.domain.model;

import com.aircargo.authservice.infrastructure.persistence.AuditEventJpaAdapter;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento de auditoría inmutable (event sourcing del módulo de auditoría).
 *
 * <p>Es un hecho que ya ocurrió: se escribe una vez y nunca se modifica. El
 * modelo no conoce JPA ni Spring; la persistencia la resuelve el adaptador
 * {@code AuditEventJpaAdapter} sobre su tabla {@code audit_event}.</p>
 */
public class AuditEvent {

    private UUID id;
    private UUID userId;
    private String email;
    private String fullName;
    private String eventType;
    private String entityType;
    private String entityId;
    private String payload;
    private String beforeValue;
    private String afterValue;
    private String ipAddress;
    private OffsetDateTime createdAt;

    public AuditEvent() {}

    public AuditEvent(UUID id, UUID userId, String email, String fullName, String eventType,
                      String entityType, String entityId, String payload,
                      String beforeValue, String afterValue, String ipAddress) {
        this.id = id;
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.eventType = eventType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.payload = payload;
        this.beforeValue = beforeValue;
        this.afterValue = afterValue;
        this.ipAddress = ipAddress;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }

    public String getBeforeValue() { return beforeValue; }
    public void setBeforeValue(String beforeValue) { this.beforeValue = beforeValue; }

    public String getAfterValue() { return afterValue; }
    public void setAfterValue(String afterValue) { this.afterValue = afterValue; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AuditEvent that = (AuditEvent) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

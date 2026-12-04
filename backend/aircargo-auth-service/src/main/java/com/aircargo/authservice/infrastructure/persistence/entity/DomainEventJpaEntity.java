package com.aircargo.authservice.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Evento de dominio append-only (event sourcing, Paso 3 del SDD).
 * Fuente de verdad del estado de los aggregates. Las tablas de estado actual
 * son proyecciones reconstruibles por replay.
 */
@Entity
@Table(name = "domain_events", indexes = {
        @Index(name = "idx_domain_events_aggregate", columnList = "aggregate_type, aggregate_id"),
        @Index(name = "idx_domain_events_type", columnList = "event_type"),
        @Index(name = "idx_domain_events_created_at", columnList = "created_at"),
        @Index(name = "idx_domain_events_user", columnList = "user_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DomainEventJpaEntity {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "aggregate_type", nullable = false, length = 100, updatable = false)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false, length = 100, updatable = false)
    private String aggregateId;

    @Column(name = "event_type", nullable = false, length = 100, updatable = false)
    private String eventType;

    @Column(name = "payload", columnDefinition = "text", updatable = false)
    private String payload;

    @Column(name = "version", nullable = false, updatable = false)
    private int version;

    @Column(name = "user_id", updatable = false)
    private UUID userId;

    @Column(name = "ip_address", length = 50, updatable = false)
    private String ipAddress;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
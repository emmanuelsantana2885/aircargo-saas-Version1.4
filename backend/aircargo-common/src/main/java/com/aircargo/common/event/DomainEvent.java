package com.aircargo.common.event;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Evento de dominio inmutable (event sourcing, Paso 3 del SDD).
 *
 * <p>Representa un hecho que ya ocurrió sobre un aggregate. Se persiste una sola
 * vez y nunca se modifica. La fuente de verdad del estado del aggregate es la
 * secuencia de estos eventos; las tablas de estado actual son proyecciones.</p>
 *
 * <p>Vive en {@code aircargo-common} para que cualquier servicio pueda publicar
 * y consumir eventos sin depender de un módulo concreto. No conoce JPA ni
 * Spring.</p>
 */
public record DomainEvent(
        UUID id,
        String aggregateType,
        String aggregateId,
        String eventType,
        String payload,
        int version,
        UUID userId,
        String ipAddress,
        OffsetDateTime createdAt
) {
    public DomainEvent {
        if (aggregateType == null || aggregateType.isBlank())
            throw new IllegalArgumentException("aggregateType requerido");
        if (aggregateId == null || aggregateId.isBlank())
            throw new IllegalArgumentException("aggregateId requerido");
        if (eventType == null || eventType.isBlank())
            throw new IllegalArgumentException("eventType requerido");
        if (version < 1) version = 1;
    }
}
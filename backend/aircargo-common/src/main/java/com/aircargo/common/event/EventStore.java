package com.aircargo.common.event;

import java.util.List;
import java.util.UUID;

/**
 * Puerto de salida (outbound port) para el event store (Paso 3 del SDD).
 *
 * <p>Es la única vía para persistir y leer eventos de dominio. La
 * implementación concreta (JPA, Mongo, etc.) vive en la capa de
 * infraestructura de cada servicio.</p>
 *
 * <p>Los eventos son append-only: nunca se actualizan ni eliminan.</p>
 */
public interface EventStore {

    /**
     * Persiste un evento de dominio. La escritura se une a la transacción del
     * llamador para que el evento quede confirmado de forma atómica con el
     * cambio de estado que lo provocó.
     */
    void append(DomainEvent event);

    /**
     * Lee todos los eventos de un aggregate ordenados por versión ascendente.
     * Sirve para reconstruir el estado del aggregate (replay).
     */
    List<DomainEvent> load(String aggregateType, String aggregateId);

    /**
     * Lee los eventos de un aggregate a partir de una versión dada (exclusiva).
     * Útil para snapshots: solo se replayan los eventos posteriores al snapshot.
     */
    List<DomainEvent> loadAfter(String aggregateType, String aggregateId, int version);

    /**
     * Devuelve la última versión persistida de un aggregate (0 si no existe).
     * Sirve para asignar la siguiente versión al publicar un evento.
     */
    int currentVersion(String aggregateType, String aggregateId);

    /**
     * Verifica si existe al menos un evento para el aggregate.
     */
    boolean exists(String aggregateType, String aggregateId);
}
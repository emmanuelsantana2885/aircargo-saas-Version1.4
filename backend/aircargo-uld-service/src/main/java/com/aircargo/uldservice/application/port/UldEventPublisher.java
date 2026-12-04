package com.aircargo.uldservice.application.port;

import java.util.UUID;

/** Publica cambios de ULD para invalidar cachés de otros servicios (best-effort). */
public interface UldEventPublisher {

    void uldUpdated(UUID uldId, String uldNumber, UUID flightId);
}

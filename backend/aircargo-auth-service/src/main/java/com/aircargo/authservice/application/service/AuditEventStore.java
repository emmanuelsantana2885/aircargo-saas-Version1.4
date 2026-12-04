package com.aircargo.authservice.application.service;

import com.aircargo.authservice.infrastructure.config.AuthInfrastructureConfig;

import com.aircargo.authservice.domain.model.AuditEvent;
import com.aircargo.authservice.domain.repository.AuditEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Write side del event store de auditoría (event sourcing).
 *
 * <p>Es la única vía para persistir un {@link AuditEvent}. La escritura se une a
 * la transacción del llamador, así el evento queda confirmado de forma atómica
 * con el cambio de estado que lo provocó; un fallo de auditoría se registra y
 * nunca rompe la operación de negocio.</p>
 *
 * <p>Vive en la capa de aplicación y depende solo del puerto de dominio; el
 * cableado lo hace {@code AuthInfrastructureConfig}.</p>
 */
public class AuditEventStore {

    private static final Logger log = LoggerFactory.getLogger(AuditEventStore.class);

    private final AuditEventRepository repository;

    public AuditEventStore(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void append(UUID userId, String email, String fullName, String eventType,
                       String entityType, String entityId, String payload, String ipAddress) {
        append(userId, email, fullName, eventType, entityType, entityId, payload, null, null, ipAddress);
    }

    @Transactional
    public void append(UUID userId, String email, String fullName, String eventType,
                       String entityType, String entityId, String payload,
                       String beforeValue, String afterValue, String ipAddress) {
        try {
            AuditEvent event = new AuditEvent(null, userId, email, fullName, eventType,
                    entityType, entityId, payload, beforeValue, afterValue,
                    com.aircargo.common.util.IpAnonymizer.truncate(ipAddress));
            repository.save(event);
        } catch (Exception e) {
            log.error("Failed to append audit event {} for user {}: {}", eventType, email, e.getMessage());
        }
    }
}

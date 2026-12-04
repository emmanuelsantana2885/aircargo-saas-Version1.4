package com.aircargo.authservice.infrastructure.messaging;

import com.aircargo.authservice.domain.model.AuditLog;
import com.aircargo.authservice.domain.repository.AuditLogRepository;
import com.aircargo.common.event.AuditLogEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Consume {@code audit.log} y persiste en {@code auth.audit_log} los eventos de
 * auditoría emitidos por los demás servicios (vía sharedAuditService de common).
 *
 * Estrategia: si un evento no puede persistirse se relanza la excepción → el
 * interceptor de retry reintenta 3 veces y, si sigue fallando, el mensaje va a la
 * DLQ ({@code aircargo.auth.audit-log.dlq}) para reproceso — nunca se pierde ni
 * se re-encola infinito.
 */
@Component
@ConditionalOnProperty(name = "app.rabbitmq.enabled", havingValue = "true", matchIfMissing = false)
public class AuditLogListener {

    private static final Logger log = LoggerFactory.getLogger(AuditLogListener.class);

    private final AuditLogRepository auditLogRepository;

    public AuditLogListener(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @RabbitListener(queues = com.aircargo.authservice.infrastructure.config.RabbitConfig.QUEUE_AUDIT_LOG, containerFactory = "retryListenerFactory")
    public void onAuditLog(AuditLogEvent event) {
        try {
            AuditLog entry = new AuditLog(null, event.userId(), event.email(), event.fullName(),
                    event.action(), event.entityType(), event.entityId(), event.details(), event.ipAddress());
            entry.setCreatedAt(event.createdAt());
            auditLogRepository.save(entry);
        } catch (Exception e) {
            log.error("No se pudo persistir evento de auditoría ({}) de {}: {}",
                    event.action(), event.email(), e.getMessage());
            throw e;
        }
    }
}
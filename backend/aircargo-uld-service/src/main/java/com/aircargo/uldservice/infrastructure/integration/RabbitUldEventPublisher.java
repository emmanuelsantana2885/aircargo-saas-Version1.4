package com.aircargo.uldservice.infrastructure.integration;

import com.aircargo.common.event.UldUpdatedEvent;
import com.aircargo.uldservice.application.port.UldEventPublisher;
import com.aircargo.uldservice.infrastructure.messaging.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Publica {@code uld.updated} para que load-planning invalide sus cachés.
 * Best-effort: un broker caído nunca debe romper el guardado del ULD.
 */
@Component
public class RabbitUldEventPublisher implements UldEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitUldEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public RabbitUldEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void uldUpdated(UUID uldId, String uldNumber, UUID flightId) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, "uld.updated",
                    new UldUpdatedEvent(uldId, uldNumber, flightId));
        } catch (Exception e) {
            log.warn("uld.updated not published for {}: {}", uldNumber, e.getMessage());
        }
    }
}

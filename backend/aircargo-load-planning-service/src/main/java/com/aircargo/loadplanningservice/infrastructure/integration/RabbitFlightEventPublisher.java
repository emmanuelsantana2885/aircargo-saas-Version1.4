package com.aircargo.loadplanningservice.infrastructure.integration;

import com.aircargo.common.event.FlightDepartedEvent;
import com.aircargo.loadplanningservice.application.port.FlightEventPublisher;
import com.aircargo.loadplanningservice.infrastructure.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Publica {@code flight.departed} para que notification-service notifique. Best-effort. */
@Component
public class RabbitFlightEventPublisher implements FlightEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitFlightEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public RabbitFlightEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void flightDeparted(UUID flightId, String flightNumber, UUID airlineId) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, "flight.departed",
                    new FlightDepartedEvent(flightId, flightNumber, airlineId));
        } catch (Exception e) {
            log.warn("flight.departed not published for {}: {}", flightId, e.getMessage());
        }
    }
}
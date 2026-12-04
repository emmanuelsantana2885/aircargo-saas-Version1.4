package com.aircargo.mawbservice.infrastructure.integration;

import com.aircargo.common.event.MawbStatusChangedEvent;
import com.aircargo.common.event.MawbUpdatedEvent;
import com.aircargo.mawbservice.application.port.MawbEventPublisher;
import com.aircargo.mawbservice.infrastructure.messaging.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class RabbitMawbEventPublisher implements MawbEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitMawbEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public RabbitMawbEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void mawbUpdated(UUID mawbId, String awbNumber, String commodityType, String status, String destination) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, "mawb.updated",
                    new MawbUpdatedEvent(mawbId, awbNumber, commodityType, status, destination));
        } catch (Exception e) {
            log.warn("mawb.updated not published for {}: {}", awbNumber, e.getMessage());
        }
    }

    @Override
    public void mawbStatusChanged(UUID mawbId, String awbNumber, String oldStatus, String newStatus) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, "mawb.status.changed",
                    new MawbStatusChangedEvent(mawbId, awbNumber, oldStatus, newStatus));
        } catch (Exception e) {
            log.warn("mawb.status.changed not published for {}: {}", awbNumber, e.getMessage());
        }
    }
}
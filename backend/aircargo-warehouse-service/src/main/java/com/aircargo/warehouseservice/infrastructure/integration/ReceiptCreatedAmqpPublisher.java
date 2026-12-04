package com.aircargo.warehouseservice.infrastructure.integration;

import com.aircargo.common.event.ReceiptCreatedEvent;
import com.aircargo.warehouseservice.application.port.ReceiptEventPublisher;
import com.aircargo.warehouseservice.infrastructure.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.UUID;

/** Publica {@code receipt.created} en el exchange compartido. Best-effort: nunca rompe la transacción. */
public class ReceiptCreatedAmqpPublisher implements ReceiptEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ReceiptCreatedAmqpPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public ReceiptCreatedAmqpPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void receiptCreated(UUID receiptId, UUID mawbId, String mawbNumber, boolean completed) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.RECEIPT_CREATED_KEY,
                    new ReceiptCreatedEvent(receiptId, mawbId, mawbNumber, completed));
        } catch (Exception e) {
            log.warn("Failed to publish receipt.created for receipt {}: {}", receiptId, e.getMessage());
        }
    }
}

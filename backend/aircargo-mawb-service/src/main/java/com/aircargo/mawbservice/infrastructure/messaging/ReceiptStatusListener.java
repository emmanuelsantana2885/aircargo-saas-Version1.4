package com.aircargo.mawbservice.infrastructure.messaging;

import com.aircargo.common.event.ReceiptCreatedEvent;
import com.aircargo.mawbservice.application.command.MawbCommandHandler;
import com.aircargo.mawbservice.application.query.MawbQueryService;
import com.aircargo.mawbservice.application.dto.MawbDTO;
import com.aircargo.mawbservice.domain.model.MawbStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
public class ReceiptStatusListener {

    private static final Logger log = LoggerFactory.getLogger(ReceiptStatusListener.class);

    private final MawbQueryService mawbQuery;
    private final MawbCommandHandler mawbCommand;

    public ReceiptStatusListener(MawbQueryService mawbQuery, MawbCommandHandler mawbCommand) {
        this.mawbQuery = mawbQuery;
        this.mawbCommand = mawbCommand;
    }

    @RabbitListener(queues = RabbitConfig.RECEIPT_SYNC_QUEUE)
    @Transactional
    public void onReceiptCreated(ReceiptCreatedEvent event) {
        if (event == null || event.mawbId() == null) {
            return;
        }
        if (!event.completed()) {
            log.debug("Receipt {} not completed yet, skipping MAWB status update", event.receiptId());
            return;
        }
        try {
            Optional<MawbDTO> mawbOpt = mawbQuery.getById(event.mawbId());
            if (mawbOpt.isPresent()) {
                MawbDTO mawb = mawbOpt.get();
                if (mawb.getStatus() == MawbStatus.BOOKED) {
                    mawbCommand.updateStatus(event.mawbId(), MawbStatus.RECEIVED);
                    log.info("Auto-set MAWB {} status to RECEIVED from completed receipt {}", event.mawbId(), event.receiptId());
                } else {
                    log.debug("MAWB {} status is {}, not BOOKED — no status change from receipt {}",
                            event.mawbId(), mawb.getStatus(), event.receiptId());
                }
            }
        } catch (Exception e) {
            log.error("Failed to auto-set MAWB {} status to RECEIVED: {}", event.mawbId(), e.getMessage(), e);
        }
    }
}
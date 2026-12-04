package com.aircargo.warehouseservice.application.command;

import com.aircargo.warehouseservice.application.dto.ReceiptPieceDTO;
import com.aircargo.warehouseservice.application.dto.WarehouseReceiptDTO;
import com.aircargo.warehouseservice.application.port.MawbNumberPort;
import com.aircargo.warehouseservice.application.port.ReceiptDocumentPort;
import com.aircargo.warehouseservice.application.port.ReceiptEventPublisher;
import com.aircargo.warehouseservice.application.service.CalcParamsResolver;
import com.aircargo.warehouseservice.domain.calc.CalcParams;
import com.aircargo.warehouseservice.domain.model.WarehouseReceipt;
import com.aircargo.warehouseservice.domain.repository.ReceiptPieceRepository;
import com.aircargo.warehouseservice.domain.repository.WarehouseReceiptRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WarehouseReceiptCommandHandlerTest {

    @Mock private WarehouseReceiptRepository receiptRepository;
    @Mock private ReceiptPieceRepository pieceRepository;
    @Mock private MawbNumberPort mawbNumberPort;
    @Mock private ReceiptEventPublisher receiptEventPublisher;
    @Mock private ReceiptDocumentPort receiptDocumentPort;
    @Mock private CalcParamsResolver calcParamsResolver;

    @InjectMocks
    private WarehouseReceiptCommandHandler commandHandler;

    private static final String MAWB_NUMBER = "406-05912970";

    private ReceiptPieceDTO samplePiece() {
        ReceiptPieceDTO p = new ReceiptPieceDTO();
        p.setPieces(1);
        p.setLengthIn(BigDecimal.TEN);
        p.setWidthIn(BigDecimal.TEN);
        p.setHeightIn(BigDecimal.TEN);
        p.setScaleWeightLbs(new BigDecimal("100"));
        return p;
    }

    private WarehouseReceiptDTO sampleDto(UUID mawbId) {
        WarehouseReceiptDTO dto = new WarehouseReceiptDTO();
        dto.setMawbId(mawbId);
        dto.setShipperName("SHIPPER CO");
        dto.setConsigneeName("CONSIGNEE CO");
        dto.setOrigin("SDQ");
        dto.setDestination("MIA");
        dto.setPrintName("Tester");
        dto.setPieces(List.of(samplePiece()));
        return dto;
    }

    @Test
    void emitReceipt_publishesReceiptCreatedEvent() {
        UUID mawbId = UUID.randomUUID();
        when(mawbNumberPort.resolve(any(), any())).thenReturn(MAWB_NUMBER);
        when(calcParamsResolver.resolveFor(any(), any())).thenReturn(CalcParams.defaults());
        when(receiptRepository.save(any(WarehouseReceipt.class))).thenAnswer(inv -> {
            WarehouseReceipt e = inv.getArgument(0);
            if (e.getId() == null) e.setId(UUID.randomUUID());
            return e;
        });

        WarehouseReceiptDTO created = commandHandler.emitReceipt(sampleDto(mawbId), null, null);

        ArgumentCaptor<UUID> mawbIdCaptor = ArgumentCaptor.forClass(UUID.class);
        ArgumentCaptor<String> mawbNumberCaptor = ArgumentCaptor.forClass(String.class);
        verify(receiptEventPublisher).receiptCreated(eq(created.getId()), mawbIdCaptor.capture(),
                mawbNumberCaptor.capture(), anyBoolean());
        assertEquals(mawbId, mawbIdCaptor.getValue());
        assertEquals(MAWB_NUMBER, mawbNumberCaptor.getValue());
    }

    @Test
    void updateReceipt_publishesReceiptCreatedEvent() {
        UUID receiptId = UUID.randomUUID();
        UUID mawbId = UUID.randomUUID();
        WarehouseReceipt existing = new WarehouseReceipt();
        existing.setId(receiptId);
        existing.setMawbId(mawbId);
        existing.setSuperseded(false);

        when(receiptRepository.findById(any())).thenReturn(Optional.of(existing));
        when(receiptRepository.save(any(WarehouseReceipt.class))).thenReturn(existing);
        when(mawbNumberPort.resolve(any(), any())).thenReturn(MAWB_NUMBER);
        when(calcParamsResolver.resolveFor(any(), any())).thenReturn(CalcParams.defaults());

        Optional<WarehouseReceiptDTO> result = commandHandler.updateReceipt(receiptId, sampleDto(mawbId));

        assertTrue(result.isPresent());
        ArgumentCaptor<String> mawbNumberCaptor = ArgumentCaptor.forClass(String.class);
        verify(receiptEventPublisher).receiptCreated(eq(receiptId), eq(mawbId),
                mawbNumberCaptor.capture(), anyBoolean());
        assertEquals(MAWB_NUMBER, mawbNumberCaptor.getValue());
    }
}
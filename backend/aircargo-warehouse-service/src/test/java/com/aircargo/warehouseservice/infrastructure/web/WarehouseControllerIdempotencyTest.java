package com.aircargo.warehouseservice.infrastructure.web;

import com.aircargo.common.audit.AuditService;
import com.aircargo.common.idempotency.JdbcIdempotencyService;
import com.aircargo.common.idempotency.StoredResponse;
import com.aircargo.warehouseservice.application.command.WarehouseReceiptCommandHandler;
import com.aircargo.warehouseservice.application.dto.WarehouseReceiptDTO;
import com.aircargo.warehouseservice.application.query.WarehouseReceiptQueryService;
import com.aircargo.warehouseservice.application.usecase.ReceiptListingUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.*;

class WarehouseControllerIdempotencyTest {

    private final WarehouseReceiptCommandHandler commandHandler = mock(WarehouseReceiptCommandHandler.class);
    private final WarehouseReceiptQueryService queryService = mock(WarehouseReceiptQueryService.class);
    private final ReceiptListingUseCase receiptService = mock(ReceiptListingUseCase.class);
    private final AuditService auditService = mock(AuditService.class);
    private final JdbcIdempotencyService idempotencyService = mock(JdbcIdempotencyService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final WarehouseController controller = new WarehouseController(
            commandHandler, queryService, receiptService, auditService, objectMapper, idempotencyService);

    @Test
    void duplicateDraftSaveReturnsStoredResponseWithoutSavingAnotherDraft() throws Exception {
        String key = "mobile-receipt-draft-1";
        WarehouseReceiptDTO draft = new WarehouseReceiptDTO();
        draft.setId(UUID.randomUUID());
        draft.setMawbId(UUID.randomUUID());
        String serialized = objectMapper.writeValueAsString(draft);
        when(idempotencyService.replay(key)).thenReturn(
                Optional.empty(), Optional.of(new StoredResponse(HttpStatus.OK.value(), serialized)));
        when(idempotencyService.claim(key, "warehouse/receipts/draft")).thenReturn(true);
        when(commandHandler.saveDraft(draft, null, "system")).thenReturn(draft);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");

        ResponseEntity<?> first = controller.saveDraft(draft, null, request, key);
        ResponseEntity<?> retry = controller.saveDraft(draft, null, request, key);

        assertEquals(HttpStatus.OK, first.getStatusCode());
        assertEquals(HttpStatus.OK, retry.getStatusCode());
        assertInstanceOf(String.class, retry.getBody());
        assertEquals(serialized, retry.getBody());
        verify(commandHandler, times(1)).saveDraft(draft, null, "system");
        verify(idempotencyService).complete(key, HttpStatus.OK.value(), serialized);
    }

    @Test
    void concurrentDraftSaveWithSameKeyReturnsConflict() {
        String key = "mobile-receipt-draft-2";
        when(idempotencyService.replay(key)).thenReturn(Optional.empty());
        when(idempotencyService.claim(key, "warehouse/receipts/draft")).thenReturn(false);

        ResponseEntity<?> response = controller.saveDraft(
                new WarehouseReceiptDTO(), null, new MockHttpServletRequest(), key);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verifyNoInteractions(commandHandler);
    }
}
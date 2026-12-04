package com.aircargo.warehouseservice.application.usecase;

import com.aircargo.common.dto.PageResponse;
import com.aircargo.warehouseservice.application.dto.WarehouseReceiptDTO;
import com.aircargo.warehouseservice.domain.model.WarehouseReceipt;
import com.aircargo.warehouseservice.application.command.WarehouseReceiptCommandHandler;
import com.aircargo.warehouseservice.domain.repository.WarehouseReceiptRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReceiptListingUseCaseTest {

    @Mock
    private WarehouseReceiptRepository receiptRepository;

    @InjectMocks
    private ReceiptListingUseCase service;

    private WarehouseReceipt sampleReceipt() {
        WarehouseReceipt r = new WarehouseReceipt();
        r.setId(UUID.randomUUID());
        r.setMawbNumber("406-05912970");
        r.setSuperseded(false);
        return r;
    }

    @Test
    void getAll_excludesSupersededReceipts() {
        when(receiptRepository.findBySupersededFalse()).thenReturn(List.of(sampleReceipt(), sampleReceipt()));

        List<WarehouseReceiptDTO> result = service.getAll();

        assertEquals(2, result.size());
        verify(receiptRepository).findBySupersededFalse();
        verify(receiptRepository, never()).findByCreatedAtAfter(any());
    }

    @Test
    void getAll_paginated_mapsPageMetadata() {
        WarehouseReceipt r1 = sampleReceipt();
        WarehouseReceipt r2 = sampleReceipt();
        Page<WarehouseReceipt> page = new PageImpl<>(List.of(r1, r2), PageRequest.of(0, 2), 5);
        when(receiptRepository.findBySupersededFalse(any(Pageable.class))).thenReturn(page);

        PageResponse<WarehouseReceiptDTO> result = service.getAll(0, 2);

        assertEquals(2, result.getContent().size());
        assertEquals(0, result.getPage());
        assertEquals(2, result.getSize());
        assertEquals(5, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
        assertTrue(result.isFirst());
        assertFalse(result.isLast());
        verify(receiptRepository).findBySupersededFalse(any(Pageable.class));
        verify(receiptRepository, never()).findBySupersededFalse();
    }

    @Test
    void getById_mapsEntity() {        WarehouseReceipt r = sampleReceipt();
        when(receiptRepository.findById(r.getId())).thenReturn(Optional.of(r));

        Optional<WarehouseReceiptDTO> result = service.getById(r.getId());

        assertTrue(result.isPresent());
        assertEquals("406-05912970", result.get().getMawbNumber());
    }

    @Test
    void save_alwaysMarksAsNonSuperseded() {
        WarehouseReceiptDTO dto = new WarehouseReceiptDTO();
        dto.setMawbNumber("406-05912970");
        dto.setSuperseded(true);

        WarehouseReceipt saved = sampleReceipt();
        when(receiptRepository.save(any(WarehouseReceipt.class))).thenReturn(saved);

        service.save(dto);

        ArgumentCaptor<WarehouseReceipt> captor = ArgumentCaptor.forClass(WarehouseReceipt.class);
        verify(receiptRepository).save(captor.capture());
        assertFalse(captor.getValue().getSuperseded());
    }

    @Test
    void delete_delegatesToRepository() {
        UUID id = UUID.randomUUID();

        service.delete(id);

        verify(receiptRepository).deleteById(id);
    }

    @Test
    void updateReceipt_mustBeTransactional() throws Exception {
        // Guard de regresión: updateReceipt borra piezas con deleteByReceiptId
        // (una operación de borrado derivada de Spring Data) que REQUIERE una
        // transacción activa. Sin @Transactional el runtime lanza
        // TransactionRequiredException (500 en PUT /api/warehouse/receipts/{id}).
        Method m = WarehouseReceiptCommandHandler.class.getMethod(
                "updateReceipt",
                UUID.class, WarehouseReceiptDTO.class);
        Transactional tx = m.getAnnotation(Transactional.class);
        assertNotNull(tx, "updateReceipt debe ser @Transactional para permitir deleteByReceiptId");
    }
}

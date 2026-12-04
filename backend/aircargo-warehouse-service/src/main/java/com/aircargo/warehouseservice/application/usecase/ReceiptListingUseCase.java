package com.aircargo.warehouseservice.application.usecase;

import com.aircargo.common.dto.PageResponse;
import com.aircargo.warehouseservice.application.dto.WarehouseReceiptDTO;
import com.aircargo.warehouseservice.domain.model.WarehouseReceipt;
import com.aircargo.warehouseservice.domain.repository.WarehouseReceiptRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Listado, consulta y borrado de recibos (los recibos superseded no se exponen). */
public class ReceiptListingUseCase {

    private final WarehouseReceiptRepository receiptRepository;

    public ReceiptListingUseCase(WarehouseReceiptRepository receiptRepository) {
        this.receiptRepository = receiptRepository;
    }

    @Cacheable("warehouse-receipts")
    public List<WarehouseReceiptDTO> getAll() {
        return receiptRepository.findBySupersededFalse().stream()
                .map(WarehouseReceiptDTO::fromDomain)
                .toList();
    }

    @Cacheable(value = "warehouse-receipts", key = "'page:' + #page + ':' + #size")
    public PageResponse<WarehouseReceiptDTO> getAll(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 1000);
        Page<WarehouseReceipt> result =
                receiptRepository.findBySupersededFalse(PageRequest.of(safePage, safeSize));
        return PageResponse.of(
                result.getContent().stream().map(WarehouseReceiptDTO::fromDomain).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements());
    }

    @Cacheable(value = "warehouse-receipts", key = "#since.toInstant().toEpochMilli()")
    public List<WarehouseReceiptDTO> getReceiptsSince(OffsetDateTime since) {
        return receiptRepository.findByCreatedAtAfter(since).stream()
                .map(WarehouseReceiptDTO::fromDomain)
                .toList();
    }

    @Cacheable(value = "warehouse-receipts", key = "#id")
    public Optional<WarehouseReceiptDTO> getById(UUID id) {
        return receiptRepository.findById(id).map(WarehouseReceiptDTO::fromDomain);
    }

    @CacheEvict(value = {"warehouse-receipts", "receipt-pieces"}, allEntries = true)
    public WarehouseReceiptDTO save(WarehouseReceiptDTO dto) {
        WarehouseReceipt receipt = WarehouseReceiptDTO.toDomain(dto);
        receipt.setSuperseded(false);
        return WarehouseReceiptDTO.fromDomain(receiptRepository.save(receipt));
    }

    @CacheEvict(value = {"warehouse-receipts", "receipt-pieces"}, allEntries = true)
    public void delete(UUID id) {
        receiptRepository.deleteById(id);
    }
}

package com.aircargo.warehouseservice.domain.repository;

import com.aircargo.warehouseservice.domain.model.WarehouseReceipt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de recibos de bodega. */
public interface WarehouseReceiptRepository {

    WarehouseReceipt save(WarehouseReceipt receipt);

    Optional<WarehouseReceipt> findById(UUID id);

    void delete(WarehouseReceipt receipt);

    void deleteById(UUID id);

    List<WarehouseReceipt> findByMawbId(UUID mawbId);

    Page<WarehouseReceipt> findByMawbId(UUID mawbId, Pageable pageable);

    List<WarehouseReceipt> findBySupersededFalse();

    Page<WarehouseReceipt> findBySupersededFalse(Pageable pageable);

    List<WarehouseReceipt> findByCreatedAtAfter(OffsetDateTime since);

    Page<WarehouseReceipt> findByCreatedAtAfter(OffsetDateTime since, Pageable pageable);

    List<WarehouseReceipt> findByMawbIdAndStatusAndSupersededFalse(UUID mawbId, String status);

    Optional<WarehouseReceipt> findFirstByMawbIdAndStatusAndSupersededFalseOrderByCreatedAtDesc(UUID mawbId, String status);

    void supersedeAllByMawbId(UUID mawbId, UUID excludeId);

    void supersedeAllByMawbId(UUID mawbId);
}

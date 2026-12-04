package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.WarehouseReceipt;

import java.util.List;

/** Puerto de persistencia de recibos de bodega. */
public interface WarehouseReceiptRepository {
    List<WarehouseReceipt> findAll();

    List<WarehouseReceipt> findBySupersededFalse();
}

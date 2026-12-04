package com.aircargo.warehouseservice.domain.repository;

import com.aircargo.warehouseservice.domain.model.ReceiptFormConfig;

import java.util.Optional;

/** Puerto de persistencia de la configuración del formulario de recibo (fila única). */
public interface ReceiptFormConfigRepository {

    ReceiptFormConfig save(ReceiptFormConfig config);

    Optional<ReceiptFormConfig> findFirstByOrderByUpdatedAtAsc();
}

package com.aircargo.warehouseservice.domain.repository;

import com.aircargo.warehouseservice.domain.model.ReceiptPiece;

import java.util.List;
import java.util.UUID;

/** Puerto de persistencia de las piezas de un recibo. */
public interface ReceiptPieceRepository {

    List<ReceiptPiece> saveAll(List<ReceiptPiece> pieces);

    List<ReceiptPiece> findByReceiptId(UUID receiptId);

    void deleteByReceiptId(UUID receiptId);
}

package com.aircargo.warehouseservice.infrastructure.persistence.repository;

import com.aircargo.warehouseservice.infrastructure.persistence.entity.ReceiptPieceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReceiptPieceJpaRepository extends JpaRepository<ReceiptPieceJpaEntity, UUID> {
    List<ReceiptPieceJpaEntity> findByReceiptId(UUID receiptId);
    void deleteByReceiptId(UUID receiptId);
}
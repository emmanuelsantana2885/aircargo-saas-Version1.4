package com.aircargo.warehouseservice.infrastructure.persistence;

import com.aircargo.warehouseservice.domain.model.ReceiptPiece;
import com.aircargo.warehouseservice.domain.repository.ReceiptPieceRepository;
import com.aircargo.warehouseservice.infrastructure.persistence.entity.ReceiptPieceJpaEntity;
import com.aircargo.warehouseservice.infrastructure.persistence.repository.ReceiptPieceJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Adaptador JPA del puerto de piezas del recibo. */
@Repository
public class ReceiptPieceJpaAdapter implements ReceiptPieceRepository {

    private final ReceiptPieceJpaRepository jpaRepository;

    public ReceiptPieceJpaAdapter(ReceiptPieceJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static ReceiptPiece toDomain(ReceiptPieceJpaEntity entity) {
        if (entity == null) return null;
        ReceiptPiece piece = new ReceiptPiece();
        BeanUtils.copyProperties(entity, piece);
        return piece;
    }

    private static ReceiptPieceJpaEntity toEntity(ReceiptPiece piece) {
        if (piece == null) return null;
        ReceiptPieceJpaEntity entity = new ReceiptPieceJpaEntity();
        BeanUtils.copyProperties(piece, entity);
        return entity;
    }

    @Override
    @Transactional
    public List<ReceiptPiece> saveAll(List<ReceiptPiece> pieces) {
        List<ReceiptPieceJpaEntity> entities = pieces.stream().map(ReceiptPieceJpaAdapter::toEntity).toList();
        return jpaRepository.saveAll(entities).stream().map(ReceiptPieceJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptPiece> findByReceiptId(UUID receiptId) {
        return jpaRepository.findByReceiptId(receiptId).stream().map(ReceiptPieceJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional
    public void deleteByReceiptId(UUID receiptId) {
        jpaRepository.deleteByReceiptId(receiptId);
    }
}

package com.aircargo.uldservice.infrastructure.persistence;

import com.aircargo.uldservice.domain.model.UldPiece;
import com.aircargo.uldservice.domain.repository.UldPieceRepository;
import com.aircargo.uldservice.infrastructure.persistence.entity.UldPieceJpaEntity;
import com.aircargo.uldservice.infrastructure.persistence.repository.UldPieceJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA de las piezas registradas en un ULD. */
@Repository
public class UldPieceJpaAdapter implements UldPieceRepository {

    private final UldPieceJpaRepository jpaRepository;

    public UldPieceJpaAdapter(UldPieceJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static UldPiece toDomain(UldPieceJpaEntity entity) {
        if (entity == null) return null;
        UldPiece piece = new UldPiece();
        BeanUtils.copyProperties(entity, piece);
        return piece;
    }

    static UldPieceJpaEntity toEntity(UldPiece piece) {
        if (piece == null) return null;
        UldPieceJpaEntity entity = new UldPieceJpaEntity();
        BeanUtils.copyProperties(piece, entity);
        return entity;
    }

    @Override
    @Transactional
    public UldPiece save(UldPiece piece) {
        return toDomain(jpaRepository.save(toEntity(piece)));
    }

    @Override
    @Transactional
    public void delete(UldPiece piece) {
        jpaRepository.delete(toEntity(piece));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldPiece> findByUldId(UUID uldId) {
        return jpaRepository.findByUldId(uldId).stream().map(UldPieceJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldPiece> findByUldIdAndMawbId(UUID uldId, UUID mawbId) {
        return jpaRepository.findByUldIdAndMawbId(uldId, mawbId).stream()
                .map(UldPieceJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UldPiece> findLastByUldIdAndMawbId(UUID uldId, UUID mawbId) {
        return jpaRepository.findFirstByUldIdAndMawbIdOrderByPieceNumberDesc(uldId, mawbId)
                .map(UldPieceJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByUldIdAndMawbId(UUID uldId, UUID mawbId) {
        return jpaRepository.countByUldIdAndMawbId(uldId, mawbId);
    }
}

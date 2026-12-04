package com.aircargo.uldservice.domain.repository;

import com.aircargo.uldservice.domain.model.UldPiece;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de piezas registradas en un ULD. */
public interface UldPieceRepository {

    UldPiece save(UldPiece piece);

    void delete(UldPiece piece);

    List<UldPiece> findByUldId(UUID uldId);

    List<UldPiece> findByUldIdAndMawbId(UUID uldId, UUID mawbId);

    Optional<UldPiece> findLastByUldIdAndMawbId(UUID uldId, UUID mawbId);

    long countByUldIdAndMawbId(UUID uldId, UUID mawbId);
}

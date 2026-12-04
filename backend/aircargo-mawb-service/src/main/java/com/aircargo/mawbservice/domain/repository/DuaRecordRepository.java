package com.aircargo.mawbservice.domain.repository;

import com.aircargo.mawbservice.domain.model.DuaRecord;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DuaRecordRepository {
    List<DuaRecord> findAllByOrderByCreatedAtDesc();
    List<DuaRecord> findByMawbIdOrderByCreatedAtDesc(UUID mawbId);
    Optional<DuaRecord> findByMawbIdAndDuaNumber(UUID mawbId, String duaNumber);
    boolean existsByMawbId(UUID mawbId);

    DuaRecord save(DuaRecord duaRecord);
    void deleteById(UUID id);
    boolean existsById(UUID id);
    Optional<DuaRecord> findById(UUID id);
}
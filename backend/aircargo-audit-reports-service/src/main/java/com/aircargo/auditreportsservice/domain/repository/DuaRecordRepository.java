package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.DuaRecord;

import java.util.UUID;

/** Puerto de persistencia de registros DUA. */
public interface DuaRecordRepository {
    boolean existsByMawbId(UUID mawbId);
}

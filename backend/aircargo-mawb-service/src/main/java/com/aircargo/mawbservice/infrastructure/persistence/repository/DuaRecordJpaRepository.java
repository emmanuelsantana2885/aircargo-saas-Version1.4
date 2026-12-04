package com.aircargo.mawbservice.infrastructure.persistence.repository;

import com.aircargo.mawbservice.infrastructure.persistence.entity.DuaRecordJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DuaRecordJpaRepository extends JpaRepository<DuaRecordJpaEntity, UUID> {
    List<DuaRecordJpaEntity> findByMawbIdOrderByCreatedAtDesc(UUID mawbId);
    List<DuaRecordJpaEntity> findAllByOrderByCreatedAtDesc();
    Optional<DuaRecordJpaEntity> findByMawbIdAndDuaNumber(UUID mawbId, String duaNumber);
    boolean existsByMawbId(UUID mawbId);
}

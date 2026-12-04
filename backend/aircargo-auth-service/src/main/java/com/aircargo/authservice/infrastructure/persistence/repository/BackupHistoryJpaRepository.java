package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.BackupHistoryJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface BackupHistoryJpaRepository extends JpaRepository<BackupHistoryJpaEntity, java.util.UUID> {
    Page<BackupHistoryJpaEntity> findByBackupType(String backupType, Pageable pageable);
    Page<BackupHistoryJpaEntity> findByStatus(String status, Pageable pageable);
    List<BackupHistoryJpaEntity> findByCreatedAtBetween(Instant start, Instant end);
    Page<BackupHistoryJpaEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(String status);
    long countByBackupType(String backupType);
}
package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.BackupHistory;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto del histórico de backups (append-only). */
public interface BackupHistoryRepository {

    BackupHistory save(BackupHistory history);

    Optional<BackupHistory> findById(UUID id);

    List<BackupHistory> findPage(int page, int size);

    List<BackupHistory> findLatest(int limit);

    List<BackupHistory> findLatestByType(String backupType, int limit);

    List<BackupHistory> findAll();

    List<BackupHistory> findByCreatedAtBetween(Instant start, Instant end);

    long count();

    long countByStatus(String status);

    long countByBackupType(String backupType);
}

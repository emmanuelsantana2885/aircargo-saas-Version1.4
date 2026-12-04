package com.aircargo.authservice.application.query;

import com.aircargo.authservice.application.dto.BackupDTOs;
import com.aircargo.authservice.domain.model.BackupConfig;
import com.aircargo.authservice.domain.model.BackupHistory;
import com.aircargo.authservice.domain.repository.BackupConfigRepository;
import com.aircargo.authservice.domain.repository.BackupHistoryRepository;

import java.io.File;
import java.util.List;
import java.util.Optional;

public class BackupConfigQueryService {

    private final BackupConfigRepository configRepo;
    private final BackupHistoryRepository historyRepo;

    public BackupConfigQueryService(BackupConfigRepository configRepo,
                                    BackupHistoryRepository historyRepo) {
        this.configRepo = configRepo;
        this.historyRepo = historyRepo;
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public BackupDTOs.BackupConfigDTO getConfig() {
        BackupConfig config = configRepo.findById().orElse(null);
        if (config == null) {
            return defaultConfig();
        }
        if (config.getBackupDir() == null || config.getBackupDir().isBlank()) {
            config.setBackupDir(defaultDir());
        }
        return BackupDTOs.BackupConfigDTO.fromEntity(config);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public BackupDTOs.BackupStatsDTO getStats() {
        BackupDTOs.BackupConfigDTO config = getConfig();
        File dir = new File(config.getBackupDir());
        List<BackupHistory> all = historyRepo.findAll();

        BackupDTOs.BackupStatsDTO stats = BackupDTOs.BackupStatsDTO.builder()
            .totalBackups((long) all.size())
            .totalSizeBytes(all.stream().mapToLong(BackupHistory::getSizeBytes).sum())
            .successCount(all.stream().filter(h -> "SUCCESS".equals(h.getStatus())).count())
            .failureCount(all.stream().filter(h -> "FAILED".equals(h.getStatus())).count())
            .preDeployCount(all.stream().filter(h -> "PRE_DEPLOY".equals(h.getBackupType())).count())
            .postDeployCount(all.stream().filter(h -> "POST_DEPLOY".equals(h.getBackupType())).count())
            .manualCount(all.stream().filter(h -> "MANUAL".equals(h.getBackupType())).count())
            .backupDir(config.getBackupDir())
            .availableSpaceBytes(dir.exists() ? dir.getUsableSpace() : 0L)
            .build();

        Optional<BackupHistory> oldest = all.stream()
            .min((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()));
        Optional<BackupHistory> newest = all.stream()
            .max((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()));

        oldest.ifPresent(h -> stats.setOldestBackup(h.getCreatedAt().toString()));
        newest.ifPresent(h -> stats.setNewestBackup(h.getCreatedAt().toString()));

        return stats;
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<BackupDTOs.BackupHistoryDTO> getHistory(int page, int size) {
        return historyRepo.findPage(page, size).stream()
            .map(BackupDTOs.BackupHistoryDTO::fromEntity)
            .toList();
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Optional<BackupDTOs.BackupHistoryDTO> getLatestBackup() {
        return historyRepo.findLatest(1).stream()
            .findFirst()
            .map(BackupDTOs.BackupHistoryDTO::fromEntity);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Optional<BackupDTOs.BackupHistoryDTO> getLatestPreDeployBackup() {
        return historyRepo.findLatestByType("PRE_DEPLOY", 1).stream()
            .findFirst()
            .map(BackupDTOs.BackupHistoryDTO::fromEntity);
    }

    private String defaultDir() {
        return System.getProperty("user.home") + "/aircargo-backups";
    }

    private BackupDTOs.BackupConfigDTO defaultConfig() {
        return BackupDTOs.BackupConfigDTO.builder()
            .id(1)
            .backupDir(defaultDir())
            .keepDays(30)
            .compressLevel(6)
            .autoBackupEnabled(true)
            .autoBackupSchedule("0 2 * * ?")
            .notifyOnSuccess(false)
            .notifyOnFailure(true)
            .notificationEmails("")
            .build();
    }
}
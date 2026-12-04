package com.aircargo.authservice.application.command;

import com.aircargo.authservice.application.dto.BackupDTOs;
import com.aircargo.authservice.domain.model.BackupConfig;
import com.aircargo.authservice.domain.repository.BackupConfigRepository;
import com.aircargo.authservice.domain.repository.BackupHistoryRepository;

import java.io.File;

public class BackupConfigCommandHandler {

    private final BackupConfigRepository configRepo;
    private final BackupHistoryRepository historyRepo;

    public BackupConfigCommandHandler(BackupConfigRepository configRepo,
                                     BackupHistoryRepository historyRepo) {
        this.configRepo = configRepo;
        this.historyRepo = historyRepo;
    }

    @org.springframework.transaction.annotation.Transactional
    public BackupDTOs.BackupConfigDTO updateConfig(BackupDTOs.BackupConfigDTO dto) {
        if (dto.getBackupDir() == null || dto.getBackupDir().isBlank()) {
            throw new IllegalArgumentException("La carpeta de backups no puede estar vacía");
        }
        File dir = new File(dto.getBackupDir());
        if (!dir.isAbsolute()) {
            throw new IllegalArgumentException("La ruta debe ser absoluta (ej. /home/usuario/aircargo-backups)");
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalArgumentException("No se pudo crear la carpeta: " + dto.getBackupDir());
        }
        if (!dir.canWrite()) {
            throw new IllegalArgumentException("Sin permisos de escritura en: " + dto.getBackupDir());
        }
        BackupConfig config = configRepo.findById().orElseGet(() -> {
            BackupConfig c = new BackupConfig();
            c.setId(1);
            return c;
        });
        config.setBackupDir(dto.getBackupDir());
        if (dto.getKeepDays() != null) {
            if (dto.getKeepDays() < 1) throw new IllegalArgumentException("La retención debe ser al menos 1 día");
            config.setKeepDays(dto.getKeepDays());
        }
        if (dto.getCompressLevel() != null) {
            if (dto.getCompressLevel() < 0 || dto.getCompressLevel() > 9) {
                throw new IllegalArgumentException("La compresión debe estar entre 0 y 9");
            }
            config.setCompressLevel(dto.getCompressLevel());
        }
        if (dto.getAutoBackupEnabled() != null) config.setAutoBackupEnabled(dto.getAutoBackupEnabled());
        if (dto.getAutoBackupSchedule() != null && !dto.getAutoBackupSchedule().isBlank()) {
            config.setAutoBackupSchedule(dto.getAutoBackupSchedule());
        }
        if (dto.getNotifyOnSuccess() != null) config.setNotifyOnSuccess(dto.getNotifyOnSuccess());
        if (dto.getNotifyOnFailure() != null) config.setNotifyOnFailure(dto.getNotifyOnFailure());
        if (dto.getNotificationEmails() != null) config.setNotificationEmails(dto.getNotificationEmails());
        config = configRepo.save(config);
        return BackupDTOs.BackupConfigDTO.fromEntity(config);
    }
}
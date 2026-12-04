package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.BackupConfig;

import java.util.Optional;

/** Puerto de la configuración singleton de backups. */
public interface BackupConfigRepository {

    Optional<BackupConfig> findById();

    BackupConfig save(BackupConfig config);
}

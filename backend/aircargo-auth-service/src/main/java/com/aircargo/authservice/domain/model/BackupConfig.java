package com.aircargo.authservice.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

public class BackupConfig {

    private Integer id;
    private String backupDir;
    private Integer keepDays;
    private Integer compressLevel;
    private Boolean autoBackupEnabled;
    private String autoBackupSchedule;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public BackupConfig() {}

    public BackupConfig(Integer id, String backupDir, Integer keepDays, Integer compressLevel, Boolean autoBackupEnabled, String autoBackupSchedule) {
        this.id = id;
        this.backupDir = backupDir;
        this.keepDays = keepDays;
        this.compressLevel = compressLevel;
        this.autoBackupEnabled = autoBackupEnabled;
        this.autoBackupSchedule = autoBackupSchedule;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getBackupDir() { return backupDir; }
    public void setBackupDir(String backupDir) { this.backupDir = backupDir; }

    public Integer getKeepDays() { return keepDays; }
    public void setKeepDays(Integer keepDays) { this.keepDays = keepDays; }

    public Integer getCompressLevel() { return compressLevel; }
    public void setCompressLevel(Integer compressLevel) { this.compressLevel = compressLevel; }

    public Boolean getAutoBackupEnabled() { return autoBackupEnabled; }
    public void setAutoBackupEnabled(Boolean autoBackupEnabled) { this.autoBackupEnabled = autoBackupEnabled; }

    public String getAutoBackupSchedule() { return autoBackupSchedule; }
    public void setAutoBackupSchedule(String autoBackupSchedule) { this.autoBackupSchedule = autoBackupSchedule; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BackupConfig that = (BackupConfig) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // --- estado persistido (completado para el adaptador JPA) ---
    private Boolean notifyOnSuccess;
    private Boolean notifyOnFailure;
    private String notificationEmails;
    private Long version;

    public Boolean getNotifyOnSuccess() { return notifyOnSuccess; }
    public void setNotifyOnSuccess(Boolean notifyOnSuccess) { this.notifyOnSuccess = notifyOnSuccess; }
    public Boolean getNotifyOnFailure() { return notifyOnFailure; }
    public void setNotifyOnFailure(Boolean notifyOnFailure) { this.notifyOnFailure = notifyOnFailure; }
    public String getNotificationEmails() { return notificationEmails; }
    public void setNotificationEmails(String notificationEmails) { this.notificationEmails = notificationEmails; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}

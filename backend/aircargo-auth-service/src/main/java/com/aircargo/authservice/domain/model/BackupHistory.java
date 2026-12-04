package com.aircargo.authservice.domain.model;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.time.Instant;
import java.util.UUID;

public class BackupHistory {

    private UUID id;
    private String fileName;
    private String filePath;
    private Long sizeBytes;
    private String backupType;
    private String status;
    private Long durationMs;
    private Instant createdAt;

    public BackupHistory() {}

    public BackupHistory(UUID id, String fileName, String filePath, Long sizeBytes, String backupType, String status, Long durationMs) {
        this.id = id;
        this.fileName = fileName;
        this.filePath = filePath;
        this.sizeBytes = sizeBytes;
        this.backupType = backupType;
        this.status = status;
        this.durationMs = durationMs;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }

    public String getBackupType() { return backupType; }
    public void setBackupType(String backupType) { this.backupType = backupType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BackupHistory that = (BackupHistory) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // --- estado persistido (completado para el adaptador JPA) ---
    private String errorMessage;
    private Instant completedAt;

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}

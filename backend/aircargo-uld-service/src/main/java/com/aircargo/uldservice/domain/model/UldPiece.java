package com.aircargo.uldservice.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public class UldPiece {

    private UUID id;

    private UUID uldId;

    private UUID mawbId;

    private String awbNumber;

    private String hawbNumber;

    private Integer pieceNumber;

    private PieceSource source = PieceSource.MANUAL;

    private UUID scannedBy;

    private OffsetDateTime scannedAt;

    private OffsetDateTime createdAt;

    public UldPiece() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUldId() { return uldId; }
    public void setUldId(UUID uldId) { this.uldId = uldId; }
    public UUID getMawbId() { return mawbId; }
    public void setMawbId(UUID mawbId) { this.mawbId = mawbId; }
    public String getAwbNumber() { return awbNumber; }
    public void setAwbNumber(String awbNumber) { this.awbNumber = awbNumber; }
    public String getHawbNumber() { return hawbNumber; }
    public void setHawbNumber(String hawbNumber) { this.hawbNumber = hawbNumber; }
    public Integer getPieceNumber() { return pieceNumber; }
    public void setPieceNumber(Integer pieceNumber) { this.pieceNumber = pieceNumber; }
    public PieceSource getSource() { return source; }
    public void setSource(PieceSource source) { this.source = source; }
    public UUID getScannedBy() { return scannedBy; }
    public void setScannedBy(UUID scannedBy) { this.scannedBy = scannedBy; }
    public OffsetDateTime getScannedAt() { return scannedAt; }
    public void setScannedAt(OffsetDateTime scannedAt) { this.scannedAt = scannedAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}

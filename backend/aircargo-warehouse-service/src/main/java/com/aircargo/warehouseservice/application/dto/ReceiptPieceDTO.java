package com.aircargo.warehouseservice.application.dto;

import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class ReceiptPieceDTO {

    private UUID id;
    private UUID receiptId;
    private UUID hawbId;
    private Integer pieceNumber;
    @PositiveOrZero
    private Integer pieces;
    @PositiveOrZero
    private BigDecimal lengthIn;
    @PositiveOrZero
    private BigDecimal widthIn;
    @PositiveOrZero
    private BigDecimal heightIn;
    @PositiveOrZero
    private BigDecimal scaleWeightLbs;
    @PositiveOrZero
    private BigDecimal scaleWeightKg;
    private BigDecimal dimWeightLbs;
    private BigDecimal dimWeightKg;
    private BigDecimal chargeableLbs;
    private BigDecimal chargeableKg;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getReceiptId() { return receiptId; }
    public void setReceiptId(UUID receiptId) { this.receiptId = receiptId; }
    public UUID getHawbId() { return hawbId; }
    public void setHawbId(UUID hawbId) { this.hawbId = hawbId; }
    public Integer getPieceNumber() { return pieceNumber; }
    public void setPieceNumber(Integer pieceNumber) { this.pieceNumber = pieceNumber; }
    public Integer getPieces() { return pieces; }
    public void setPieces(Integer pieces) { this.pieces = pieces; }
    public BigDecimal getLengthIn() { return lengthIn; }
    public void setLengthIn(BigDecimal lengthIn) { this.lengthIn = lengthIn; }
    public BigDecimal getWidthIn() { return widthIn; }
    public void setWidthIn(BigDecimal widthIn) { this.widthIn = widthIn; }
    public BigDecimal getHeightIn() { return heightIn; }
    public void setHeightIn(BigDecimal heightIn) { this.heightIn = heightIn; }
    public BigDecimal getScaleWeightLbs() { return scaleWeightLbs; }
    public void setScaleWeightLbs(BigDecimal scaleWeightLbs) { this.scaleWeightLbs = scaleWeightLbs; }
    public BigDecimal getScaleWeightKg() { return scaleWeightKg; }
    public void setScaleWeightKg(BigDecimal scaleWeightKg) { this.scaleWeightKg = scaleWeightKg; }
    public BigDecimal getDimWeightLbs() { return dimWeightLbs; }
    public void setDimWeightLbs(BigDecimal dimWeightLbs) { this.dimWeightLbs = dimWeightLbs; }
    public BigDecimal getDimWeightKg() { return dimWeightKg; }
    public void setDimWeightKg(BigDecimal dimWeightKg) { this.dimWeightKg = dimWeightKg; }
    public BigDecimal getChargeableLbs() { return chargeableLbs; }
    public void setChargeableLbs(BigDecimal chargeableLbs) { this.chargeableLbs = chargeableLbs; }
    public BigDecimal getChargeableKg() { return chargeableKg; }
    public void setChargeableKg(BigDecimal chargeableKg) { this.chargeableKg = chargeableKg; }

    public static ReceiptPieceDTO fromDomain(com.aircargo.warehouseservice.domain.model.ReceiptPiece piece) {
        if (piece == null) return null;
        ReceiptPieceDTO dto = new ReceiptPieceDTO();
        dto.setId(piece.getId());
        dto.setReceiptId(piece.getReceiptId());
        dto.setHawbId(piece.getHawbId());
        dto.setPieceNumber(piece.getPieceNumber());
        dto.setPieces(piece.getPieces());
        dto.setLengthIn(piece.getLengthIn());
        dto.setWidthIn(piece.getWidthIn());
        dto.setHeightIn(piece.getHeightIn());
        dto.setScaleWeightLbs(piece.getScaleWeightLbs());
        dto.setScaleWeightKg(piece.getScaleWeightKg());
        dto.setDimWeightLbs(piece.getDimWeightLbs());
        dto.setDimWeightKg(piece.getDimWeightKg());
        dto.setChargeableLbs(piece.getChargeableLbs());
        dto.setChargeableKg(piece.getChargeableKg());
        return dto;
    }

    public static com.aircargo.warehouseservice.domain.model.ReceiptPiece toDomain(ReceiptPieceDTO dto) {
        if (dto == null) return null;
        com.aircargo.warehouseservice.domain.model.ReceiptPiece piece = new com.aircargo.warehouseservice.domain.model.ReceiptPiece();
        piece.setId(dto.getId());
        piece.setReceiptId(dto.getReceiptId());
        piece.setHawbId(dto.getHawbId());
        piece.setPieceNumber(dto.getPieceNumber());
        piece.setPieces(dto.getPieces());
        piece.setLengthIn(dto.getLengthIn());
        piece.setWidthIn(dto.getWidthIn());
        piece.setHeightIn(dto.getHeightIn());
        piece.setScaleWeightLbs(dto.getScaleWeightLbs());
        piece.setScaleWeightKg(dto.getScaleWeightKg());
        piece.setDimWeightLbs(dto.getDimWeightLbs());
        piece.setDimWeightKg(dto.getDimWeightKg());
        piece.setChargeableLbs(dto.getChargeableLbs());
        piece.setChargeableKg(dto.getChargeableKg());
        return piece;
    }
}
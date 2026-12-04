package com.aircargo.warehouseservice.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public class ReceiptPiece {

    private UUID id;

    private UUID receiptId;

    private UUID hawbId;

    private Integer pieceNumber;

    private Integer pieces;

    private BigDecimal lengthIn;

    private BigDecimal widthIn;

    private BigDecimal heightIn;

    private BigDecimal scaleWeightLbs;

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
}
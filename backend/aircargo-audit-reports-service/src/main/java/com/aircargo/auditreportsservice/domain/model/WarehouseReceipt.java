package com.aircargo.auditreportsservice.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class WarehouseReceipt {
    private UUID id;
    private UUID airlineId;
    private UUID mawbId;
    private String shipperName;
    private String consigneeName;
    private String origin;
    private String destination;
    private Integer pieceCount;
    private Integer awbReportedPieces;
    private BigDecimal actualWeightKg;
    private BigDecimal chargeableWeightKg;
    private BigDecimal actualWeightLbs;
    private BigDecimal chargeableWeightLbs;
    private Boolean cashOnly;
    private Boolean bookedInAcoms;
    private Boolean docsProvided;
    private Boolean customsCompleted;
    private Boolean preBuilt;
    private String createdByName;
    private OffsetDateTime receiptDate;
    private Boolean superseded;
    private OffsetDateTime createdAt;
}
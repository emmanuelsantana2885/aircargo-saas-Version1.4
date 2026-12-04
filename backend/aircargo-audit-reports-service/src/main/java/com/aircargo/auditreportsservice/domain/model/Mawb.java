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
public class Mawb {
    private UUID id;
    private UUID airlineId;
    private UUID flightId;
    private String awbNumber;
    private String shipperName;
    private String consigneeName;
    private String origin;
    private String destination;
    private Integer pieces;
    private BigDecimal reportedWeightKg;
    private BigDecimal chargeableWeightKg;
    private String commodityType;
    private String status;
    private Boolean cashOnly;
    private Boolean preBuilt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
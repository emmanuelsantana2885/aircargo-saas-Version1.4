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
public class Uld {
    private UUID id;
    private UUID airlineId;
    private UUID flightId;
    private String uldNumber;
    private String uldType;
    private String position;
    private String status;
    private BigDecimal tareLbs;
    private BigDecimal grossWeightLbs;
    private BigDecimal netWeightLbs;
    private BigDecimal tareKg;
    private BigDecimal grossWeightKg;
    private BigDecimal netWeightKg;
    private String sealNumber;
    private OffsetDateTime createdAt;
}
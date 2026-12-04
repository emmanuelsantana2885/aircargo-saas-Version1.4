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
public class Booking {
    private UUID id;
    private UUID airlineId;
    private UUID flightId;
    private UUID mawbId;
    private String awbNumber;
    private String clientName;
    private String shipperName;
    private String cnee;
    private String destination;
    private Integer skids;
    private Integer units;
    private BigDecimal reservedKg;
    private BigDecimal confirmedKg;
    private BigDecimal receivedKg;
    private BigDecimal fulfillmentPct;
    private String commodityType;
    private String priority;
    private Boolean isConfirmed;
    private OffsetDateTime createdAt;
}
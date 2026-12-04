package com.aircargo.auditreportsservice.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class Flight {
    private UUID id;
    private UUID airlineId;
    private String flightNumber;
    private String origin;
    private String destination;
    private String aircraftReg;
    private String aircraftType;
    private LocalDate flightDate;
    private String status;
    private BigDecimal maxPayloadKg;
    private OffsetDateTime createdAt;
}
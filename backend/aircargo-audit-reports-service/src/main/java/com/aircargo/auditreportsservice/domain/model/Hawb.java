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
public class Hawb {
    private UUID id;
    private UUID mawbId;
    private String hawbNumber;
    private String consigneeName;
    private Integer pieces;
    private BigDecimal weightKg;
    private String destination;
    private OffsetDateTime createdAt;
}
package com.aircargo.auditreportsservice.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class UldAwb {
    private UUID id;
    private UUID uldId;
    private UUID mawbId;
    private String destination;
    private Integer pieces;
}
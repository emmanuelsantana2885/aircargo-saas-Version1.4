package com.aircargo.auditreportsservice.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class AuditLog {
    private UUID id;
    private UUID userId;
    private String email;
    private String fullName;
    private String action;
    private String entityType;
    private String entityId;
    private String details;
    private OffsetDateTime createdAt;
}
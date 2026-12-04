package com.aircargo.notificationservice.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class Notification {

    private UUID id;
    private UUID userId;
    private NotificationType type;
    private String title;
    private String body;
    private String entityType;
    private UUID entityId;
    private boolean isRead = false;
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
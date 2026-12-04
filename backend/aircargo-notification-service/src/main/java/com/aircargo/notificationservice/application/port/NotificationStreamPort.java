package com.aircargo.notificationservice.application.port;

import com.aircargo.notificationservice.application.dto.NotificationDTO;
import java.util.UUID;

public interface NotificationStreamPort {

    void send(UUID userId, NotificationDTO notification);
}
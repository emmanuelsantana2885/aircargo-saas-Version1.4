package com.aircargo.notificationservice.application.command;

import com.aircargo.notificationservice.application.dto.NotificationDTO;
import com.aircargo.notificationservice.application.port.NotificationStreamPort;
import com.aircargo.notificationservice.domain.model.Notification;
import com.aircargo.notificationservice.domain.model.NotificationType;
import com.aircargo.notificationservice.domain.repository.NotificationRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Transactional
public class NotificationCommandHandler {

    private final NotificationRepository repository;
    private final NotificationStreamPort streamPort;

    public NotificationCommandHandler(NotificationRepository repository, NotificationStreamPort streamPort) {
        this.repository = repository;
        this.streamPort = streamPort;
    }

    @CacheEvict(value = {"notifications", "notifications-unread"}, key = "#notificationId")
    public NotificationDTO markAsRead(UUID notificationId) {
        Notification notification = repository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + notificationId));
        notification.setRead(true);
        return NotificationDTO.fromEntity(repository.save(notification));
    }

    @CacheEvict(value = {"notifications", "notifications-unread"}, allEntries = true)
    public void createNotification(UUID userId, String type, String title, String body,
                                  String entityType, UUID entityId) {
        NotificationType notificationType;
        try {
            notificationType = NotificationType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            notificationType = NotificationType.EMAIL;
        }
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(notificationType);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setEntityType(entityType);
        notification.setEntityId(entityId);
        notification.setRead(false);
        notification.setCreatedAt(OffsetDateTime.now());
        Notification saved = repository.save(notification);
        // Push en vivo (best-effort): un fallo de SSE nunca debe romper el guardado.
        try {
            streamPort.send(userId, NotificationDTO.fromEntity(saved));
        } catch (Exception e) {
            // silent — la notificación ya quedó persistida
        }
    }

    @CacheEvict(value = {"notifications", "notifications-unread"}, allEntries = true)
    public void deleteNotification(UUID notificationId) {
        repository.deleteById(notificationId);
    }
}
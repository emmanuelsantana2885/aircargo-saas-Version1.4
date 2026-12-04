package com.aircargo.notificationservice.application.query;

import com.aircargo.notificationservice.application.dto.NotificationDTO;
import com.aircargo.notificationservice.domain.repository.NotificationRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Transactional(readOnly = true)
public class NotificationQueryService {

    private final NotificationRepository repository;

    public NotificationQueryService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Cacheable(value = "notifications", key = "#userId")
    public List<NotificationDTO> getNotificationsByUserId(UUID userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(NotificationDTO::fromEntity).toList();
    }

    @Cacheable(value = "notifications-unread", key = "#userId")
    public List<NotificationDTO> getUnreadNotificationsByUserId(UUID userId) {
        return repository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId)
                .stream().map(NotificationDTO::fromEntity).toList();
    }

    public long getUnreadCount(UUID userId) {
        return repository.countByUserIdAndIsReadFalse(userId);
    }
}
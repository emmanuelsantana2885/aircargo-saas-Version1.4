package com.aircargo.notificationservice.domain.repository;

import com.aircargo.notificationservice.domain.model.Notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    List<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<Notification> findByUserIdAndIsReadFalseOrderByCreatedAtDesc(UUID userId);

    long countByUserIdAndIsReadFalse(UUID userId);

    Optional<Notification> findById(UUID id);

    Notification save(Notification notification);

    void deleteById(UUID id);
}
package com.aircargo.notificationservice.infrastructure.persistence;

import com.aircargo.notificationservice.domain.model.Notification;
import com.aircargo.notificationservice.domain.model.NotificationType;
import com.aircargo.notificationservice.domain.repository.NotificationRepository;
import com.aircargo.notificationservice.infrastructure.persistence.entity.NotificationJpaEntity;
import com.aircargo.notificationservice.infrastructure.persistence.repository.NotificationJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class NotificationJpaAdapter implements NotificationRepository {

    private final NotificationJpaRepository jpaRepository;

    public NotificationJpaAdapter(NotificationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static Notification toDomain(NotificationJpaEntity entity) {
        if (entity == null) return null;
        Notification n = new Notification();
        BeanUtils.copyProperties(entity, n);
        return n;
    }

    static NotificationJpaEntity toEntity(Notification n) {
        if (n == null) return null;
        NotificationJpaEntity entity = new NotificationJpaEntity();
        BeanUtils.copyProperties(n, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId) {
        return jpaRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findByUserIdAndIsReadFalseOrderByCreatedAtDesc(UUID userId) {
        return jpaRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId).stream()
                .map(NotificationJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByUserIdAndIsReadFalse(UUID userId) {
        return jpaRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> findById(UUID id) {
        return jpaRepository.findById(id).map(NotificationJpaAdapter::toDomain);
    }

    @Override
    @Transactional
    public Notification save(Notification notification) {
        return toDomain(jpaRepository.save(toEntity(notification)));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
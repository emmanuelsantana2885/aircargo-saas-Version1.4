package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.infrastructure.persistence.entity.BackupHistoryJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.BackupHistoryJpaRepository;
import com.aircargo.authservice.domain.model.BackupHistory;
import com.aircargo.authservice.domain.repository.BackupHistoryRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link BackupHistoryRepository}: traduce entre el modelo de dominio
 * y la entidad de persistencia.
 */
@Component
public class BackupHistoryJpaAdapter implements BackupHistoryRepository {

    private final BackupHistoryJpaRepository repository;

    public BackupHistoryJpaAdapter(BackupHistoryJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public BackupHistory save(BackupHistory history) { return toDomain(repository.save(toEntity(history))); }

    @Override
    public Optional<BackupHistory> findById(UUID id) { return repository.findById(id).map(BackupHistoryJpaAdapter::toDomain); }

    @Override
    public List<BackupHistory> findPage(int page, int size) { return repository.findAllByOrderByCreatedAtDesc(org.springframework.data.domain.PageRequest.of(page, size)).map(BackupHistoryJpaAdapter::toDomain).getContent(); }

    @Override
    public List<BackupHistory> findLatest(int limit) { return repository.findAllByOrderByCreatedAtDesc(org.springframework.data.domain.PageRequest.of(0, limit)).map(BackupHistoryJpaAdapter::toDomain).getContent(); }

    @Override
    public List<BackupHistory> findLatestByType(String backupType, int limit) { return repository.findByBackupType(backupType, org.springframework.data.domain.PageRequest.of(0, limit)).map(BackupHistoryJpaAdapter::toDomain).getContent(); }

    @Override
    public List<BackupHistory> findAll() { return repository.findAll().stream().map(BackupHistoryJpaAdapter::toDomain).toList(); }

    @Override
    public List<BackupHistory> findByCreatedAtBetween(java.time.Instant start, java.time.Instant end) { return repository.findByCreatedAtBetween(start, end).stream().map(BackupHistoryJpaAdapter::toDomain).toList(); }

    @Override
    public long count() { return repository.count(); }

    @Override
    public long countByStatus(String status) { return repository.countByStatus(status); }

    @Override
    public long countByBackupType(String backupType) { return repository.countByBackupType(backupType); }

    static BackupHistory toDomain(BackupHistoryJpaEntity entity) {
        if (entity == null) return null;
        BackupHistory domain = new BackupHistory();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static BackupHistoryJpaEntity toEntity(BackupHistory domain) {
        if (domain == null) return null;
        BackupHistoryJpaEntity entity = new BackupHistoryJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

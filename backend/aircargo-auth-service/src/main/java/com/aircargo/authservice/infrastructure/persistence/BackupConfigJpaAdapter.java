package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.infrastructure.persistence.entity.BackupConfigJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.BackupConfigJpaRepository;
import com.aircargo.authservice.domain.model.BackupConfig;
import com.aircargo.authservice.domain.repository.BackupConfigRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link BackupConfigRepository}: traduce entre el modelo de dominio
 * y la entidad de persistencia.
 */
@Component
public class BackupConfigJpaAdapter implements BackupConfigRepository {

    private final BackupConfigJpaRepository repository;

    public BackupConfigJpaAdapter(BackupConfigJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<BackupConfig> findById() { return repository.findById(1).map(BackupConfigJpaAdapter::toDomain); }

    @Override
    public BackupConfig save(BackupConfig config) { return toDomain(repository.save(toEntity(config))); }

    static BackupConfig toDomain(BackupConfigJpaEntity entity) {
        if (entity == null) return null;
        BackupConfig domain = new BackupConfig();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static BackupConfigJpaEntity toEntity(BackupConfig domain) {
        if (domain == null) return null;
        BackupConfigJpaEntity entity = new BackupConfigJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

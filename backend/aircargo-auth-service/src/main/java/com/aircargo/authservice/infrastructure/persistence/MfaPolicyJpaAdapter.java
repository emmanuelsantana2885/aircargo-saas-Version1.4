package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.infrastructure.persistence.entity.MfaPolicyJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.MfaPolicyJpaRepository;
import com.aircargo.authservice.domain.model.MfaPolicy;
import com.aircargo.authservice.domain.repository.MfaPolicyRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link MfaPolicyRepository}: traduce entre el modelo de dominio
 * y la entidad de persistencia.
 */
@Component
public class MfaPolicyJpaAdapter implements MfaPolicyRepository {

    private final MfaPolicyJpaRepository repository;

    public MfaPolicyJpaAdapter(MfaPolicyJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public MfaPolicy save(MfaPolicy policy) { return toDomain(repository.save(toEntity(policy))); }

    @Override
    public Optional<MfaPolicy> findById(Integer id) { return repository.findById(id).map(MfaPolicyJpaAdapter::toDomain); }

    @Override
    public Optional<MfaPolicy> findSingleton() { return repository.findById(1).map(MfaPolicyJpaAdapter::toDomain); }

    @Override
    public List<MfaPolicy> findAll() { return repository.findAll().stream().map(MfaPolicyJpaAdapter::toDomain).toList(); }

    @Override
    public void deleteById(Integer id) { repository.deleteById(id); }

    static MfaPolicy toDomain(MfaPolicyJpaEntity entity) {
        if (entity == null) return null;
        MfaPolicy domain = new MfaPolicy();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static MfaPolicyJpaEntity toEntity(MfaPolicy domain) {
        if (domain == null) return null;
        MfaPolicyJpaEntity entity = new MfaPolicyJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.infrastructure.persistence.entity.MfaRecoveryCodeJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.MfaRecoveryCodeJpaRepository;
import com.aircargo.authservice.domain.model.MfaRecoveryCode;
import com.aircargo.authservice.domain.repository.MfaRecoveryCodeRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link MfaRecoveryCodeRepository}: traduce entre el modelo de dominio
 * y la entidad de persistencia.
 */
@Component
public class MfaRecoveryCodeJpaAdapter implements MfaRecoveryCodeRepository {

    private final MfaRecoveryCodeJpaRepository repository;

    public MfaRecoveryCodeJpaAdapter(MfaRecoveryCodeJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public MfaRecoveryCode save(MfaRecoveryCode code) { return toDomain(repository.save(toEntity(code))); }

    @Override
    public Optional<MfaRecoveryCode> findById(UUID id) { return repository.findById(id).map(MfaRecoveryCodeJpaAdapter::toDomain); }

    @Override
    public Optional<MfaRecoveryCode> findByCodeHash(String codeHash) { return repository.findByCodeHashAndUsedAtIsNull(codeHash).map(MfaRecoveryCodeJpaAdapter::toDomain); }

    @Override
    public List<MfaRecoveryCode> findByUserId(UUID userId) { return repository.findByUserIdAndUsedAtIsNull(userId).stream().map(MfaRecoveryCodeJpaAdapter::toDomain).toList(); }

    @Override
    public void deleteById(UUID id) { repository.deleteById(id); }

    @Override
    public void deleteByUserId(UUID userId) { repository.deleteByUserId(userId); }

    @Override
    public void deleteUsedCodes() { repository.deleteUsedCodes(); }

    @Override
    public long countByUserId(UUID userId) { return repository.countByUserId(userId); }

    static MfaRecoveryCode toDomain(MfaRecoveryCodeJpaEntity entity) {
        if (entity == null) return null;
        MfaRecoveryCode domain = new MfaRecoveryCode();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static MfaRecoveryCodeJpaEntity toEntity(MfaRecoveryCode domain) {
        if (domain == null) return null;
        MfaRecoveryCodeJpaEntity entity = new MfaRecoveryCodeJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

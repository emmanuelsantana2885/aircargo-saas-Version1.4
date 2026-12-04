package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.infrastructure.persistence.entity.PasswordResetTokenJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.PasswordResetTokenJpaRepository;
import com.aircargo.authservice.domain.model.PasswordResetToken;
import com.aircargo.authservice.domain.repository.PasswordResetTokenRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link PasswordResetTokenRepository}: traduce entre el modelo de dominio
 * y la entidad de persistencia.
 */
@Component
public class PasswordResetTokenJpaAdapter implements PasswordResetTokenRepository {

    private final PasswordResetTokenJpaRepository repository;

    public PasswordResetTokenJpaAdapter(PasswordResetTokenJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        // Misma regla que AuthSessionJpaAdapter: una fila existente (con id) se
        // actualiza sobre la entidad gestionada; si no, INSERT. Evita que un
        // re-save degenere en INSERT y choque con el índice único de token_hash.
        PasswordResetTokenJpaEntity entity = token.getId() != null
                ? repository.findById(token.getId()).orElseGet(PasswordResetTokenJpaEntity::new)
                : new PasswordResetTokenJpaEntity();
        org.springframework.beans.BeanUtils.copyProperties(token, entity);
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<PasswordResetToken> findById(UUID id) { return repository.findById(id).map(PasswordResetTokenJpaAdapter::toDomain); }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) { return repository.findByTokenHashAndUsedAtIsNull(tokenHash).map(PasswordResetTokenJpaAdapter::toDomain); }

    @Override
    public List<PasswordResetToken> findByUserId(UUID userId) { return repository.findByUserIdAndUsedAtIsNull(userId).stream().map(PasswordResetTokenJpaAdapter::toDomain).toList(); }

    @Override
    public void deleteById(UUID id) { repository.deleteById(id); }

    @Override
    public void deleteByUserId(UUID userId) { repository.deleteByUserId(userId); }

    @Override
    public void deleteUsedTokens() { repository.deleteUsedTokens(); }

    @Override
    public long countByUserId(UUID userId) { return repository.countByUserId(userId); }

    static PasswordResetToken toDomain(PasswordResetTokenJpaEntity entity) {
        if (entity == null) return null;
        PasswordResetToken domain = new PasswordResetToken();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static PasswordResetTokenJpaEntity toEntity(PasswordResetToken domain) {
        if (domain == null) return null;
        PasswordResetTokenJpaEntity entity = new PasswordResetTokenJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

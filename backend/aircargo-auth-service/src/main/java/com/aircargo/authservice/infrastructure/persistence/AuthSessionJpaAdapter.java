package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.domain.model.AuthSession;
import com.aircargo.authservice.domain.repository.AuthSessionRepository;
import com.aircargo.authservice.infrastructure.persistence.entity.AuthSessionJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.AuthSessionJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA del puerto {@link AuthSessionRepository}. */
@Component
public class AuthSessionJpaAdapter implements AuthSessionRepository {

    private final AuthSessionJpaRepository repository;

    public AuthSessionJpaAdapter(AuthSessionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public AuthSession save(AuthSession session) {
        // Si la fila ya existe (trae id) se copia sobre la entidad gestionada:
        // un save() con la copia desacoplada podía degenerar en INSERT y chocar
        // con el índice único de token_hash durante el camino de gracia.
        AuthSessionJpaEntity entity = session.getId() != null
                ? repository.findById(session.getId()).orElseGet(AuthSessionJpaEntity::new)
                : new AuthSessionJpaEntity();
        BeanUtils.copyProperties(session, entity);
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<AuthSession> findById(UUID id) {
        return repository.findById(id).map(AuthSessionJpaAdapter::toDomain);
    }

    @Override
    public Optional<AuthSession> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(AuthSessionJpaAdapter::toDomain);
    }

    @Override
    public List<AuthSession> findByUserId(UUID userId) {
        return repository.findByUserId(userId).stream().map(AuthSessionJpaAdapter::toDomain).toList();
    }

    @Override
    public int rotate(String tokenHash, OffsetDateTime rotatedAt, String replacedBy) {
        return repository.rotate(tokenHash, rotatedAt, replacedBy);
    }

    @Override
    public int revokeAllForUser(UUID userId) {
        return repository.revokeAllForUser(userId);
    }

    @Override
    public int deleteByExpiresAtBefore(OffsetDateTime before) {
        return repository.deleteByExpiresAtBefore(before);
    }

    @Override
    public long count() {
        return repository.count();
    }

    static AuthSession toDomain(AuthSessionJpaEntity entity) {
        if (entity == null) return null;
        AuthSession domain = new AuthSession();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static AuthSessionJpaEntity toEntity(AuthSession domain) {
        if (domain == null) return null;
        AuthSessionJpaEntity entity = new AuthSessionJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

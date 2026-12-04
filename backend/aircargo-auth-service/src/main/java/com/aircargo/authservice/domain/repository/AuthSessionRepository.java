package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.AuthSession;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de las sesiones emitidas (solo hash del refresh token). */
public interface AuthSessionRepository {

    AuthSession save(AuthSession session);

    Optional<AuthSession> findById(UUID id);

    Optional<AuthSession> findByTokenHash(String tokenHash);

    List<AuthSession> findByUserId(UUID userId);

    /** Rotación atómica: devuelve 1 solo si esta operación ganó la carrera. */
    int rotate(String tokenHash, OffsetDateTime rotatedAt, String replacedBy);

    int revokeAllForUser(UUID userId);

    int deleteByExpiresAtBefore(OffsetDateTime before);

    long count();
}

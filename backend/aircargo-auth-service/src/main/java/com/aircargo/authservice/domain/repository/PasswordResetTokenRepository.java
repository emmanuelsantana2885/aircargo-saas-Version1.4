package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.PasswordResetToken;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository {
    PasswordResetToken save(PasswordResetToken token);
    Optional<PasswordResetToken> findById(UUID id);
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
    List<PasswordResetToken> findByUserId(UUID userId);
    void deleteById(UUID id);
    void deleteByUserId(UUID userId);
    void deleteUsedTokens();
    long countByUserId(UUID userId);
}

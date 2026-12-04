package com.aircargo.authservice.application.query;

import com.aircargo.authservice.domain.model.PasswordResetToken;
import com.aircargo.authservice.application.command.PasswordResetCommandHandler;
import com.aircargo.authservice.domain.repository.PasswordResetTokenRepository;

import java.util.Optional;

public class PasswordResetQueryService {

    private final PasswordResetTokenRepository repository;

    public PasswordResetQueryService(PasswordResetTokenRepository repository) {
        this.repository = repository;
    }

    public Optional<PasswordResetToken> validate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        return repository.findByTokenHash(PasswordResetCommandHandler.sha256Hex(rawToken))
                .filter(t -> t.getExpiresAt().isAfter(java.time.OffsetDateTime.now()));
    }
}
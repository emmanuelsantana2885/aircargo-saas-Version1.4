package com.aircargo.authservice.application.command;

import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.application.service.TokenRevocationService;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

public class MfaCommandHandler {

    private final AppUserRepository userRepository;
    private final TokenRevocationService tokenRevocationService;

    public MfaCommandHandler(AppUserRepository userRepository,
                             TokenRevocationService tokenRevocationService) {
        this.userRepository = userRepository;
        this.tokenRevocationService = tokenRevocationService;
    }

    @Transactional
    public void enableMfa(UUID userId, String secret) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setMfaSecret(secret);
            user.setMfaEnabled(true);
            user.setMfaLocked(false);
            user.setMfaFailedAttempts(0);
            user.setMfaEnrolledAt(java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC));
            userRepository.save(user);
        });
    }

    @Transactional
    public void disableMfa(UUID userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setMfaSecret(null);
            user.setMfaEnabled(false);
            user.setMfaLocked(false);
            user.setMfaFailedAttempts(0);
            user.setMfaEnrolledAt(null);
            userRepository.save(user);
        });
    }

    @Transactional
    public void resetUserMfa(UUID userId) {
        disableMfa(userId);
        tokenRevocationService.bump(userId);
    }

    @Transactional
    public void lockMfa(UUID userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setMfaLocked(true);
            userRepository.save(user);
        });
    }

    @Transactional
    public void unlockMfa(UUID userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setMfaLocked(false);
            user.setMfaFailedAttempts(0);
            userRepository.save(user);
        });
    }
}

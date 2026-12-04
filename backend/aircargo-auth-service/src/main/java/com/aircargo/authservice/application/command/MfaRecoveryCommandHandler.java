package com.aircargo.authservice.application.command;

import com.aircargo.authservice.infrastructure.integration.MailService;
import com.aircargo.authservice.domain.model.MfaRecoveryCode;
import com.aircargo.authservice.domain.repository.MfaRecoveryCodeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Comandos de recuperación MFA (escritura). */
public class MfaRecoveryCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(MfaRecoveryCommandHandler.class);

    public static final int MAX_ATTEMPTS = 5;

    private final MfaRecoveryCodeRepository repository;
    private final MailService mailService;
    private final int expiryMinutes;
    private final int resendCooldownSeconds;
    private final boolean exposeCode;
    private final SecureRandom random = new SecureRandom();

    public MfaRecoveryCommandHandler(MfaRecoveryCodeRepository repository,
                                     MailService mailService,
                                     int expiryMinutes,
                                     int resendCooldownSeconds,
                                     boolean exposeCode) {
        this.repository = repository;
        this.mailService = mailService;
        this.expiryMinutes = expiryMinutes;
        this.resendCooldownSeconds = Math.max(0, resendCooldownSeconds);
        this.exposeCode = exposeCode;
    }

    @Transactional
    public Optional<String> createCode(UUID userId, String email) {
        OffsetDateTime now = OffsetDateTime.now();
        List<MfaRecoveryCode> pending = repository.findByUserId(userId);

        MfaRecoveryCode active = pending.stream()
                .filter(c -> c.getExpiresAt().isAfter(now))
                .findFirst()
                .orElse(null);

        if (active != null) {
            OffsetDateTime lastSent = active.getExpiresAt().minusMinutes(expiryMinutes);
            if (lastSent.plusSeconds(resendCooldownSeconds).isAfter(now)) {
                log.info("MFA recovery: reenvío bloqueado por cooldown para usuario {}", userId);
                return Optional.empty();
            }
            pending.stream().filter(c -> c != active).forEach(c -> c.setUsedAt(now));
            String code = newCode();
            active.setCodeHash(PasswordResetCommandHandler.sha256Hex(code));
            active.setExpiresAt(now.plusMinutes(expiryMinutes));
            mailService.sendMfaRecoveryCode(email, code, expiryMinutes);
            return exposeCode ? Optional.of(code) : Optional.empty();
        }

        pending.forEach(c -> c.setUsedAt(now));
        String code = newCode();
        MfaRecoveryCode entity = new MfaRecoveryCode();
        entity.setUserId(userId);
        entity.setCodeHash(PasswordResetCommandHandler.sha256Hex(code));
        entity.setExpiresAt(now.plusMinutes(expiryMinutes));
        repository.save(entity);

        mailService.sendMfaRecoveryCode(email, code, expiryMinutes);
        return exposeCode ? Optional.of(code) : Optional.empty();
    }

    @Transactional
    public boolean confirmCode(UUID userId, String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        String hash = PasswordResetCommandHandler.sha256Hex(code.trim());
        List<MfaRecoveryCode> pending = repository.findByUserId(userId);
        if (pending.isEmpty()) {
            return false;
        }
        MfaRecoveryCode match = pending.stream()
                .filter(c -> c.getCodeHash().equals(hash))
                .findFirst()
                .orElse(null);

        OffsetDateTime now = OffsetDateTime.now();
        if (match == null) {
            for (MfaRecoveryCode c : pending) {
                if (c.getAttempts() < MAX_ATTEMPTS) {
                    c.setAttempts(c.getAttempts() + 1);
                }
            }
            return false;
        }
        if (match.getAttempts() >= MAX_ATTEMPTS || match.getExpiresAt().isBefore(now)) {
            return false;
        }
        match.setUsedAt(now);
        return true;
    }

    private String newCode() {
        return String.format("%06d", random.nextInt(1_000_000));
    }
}

package com.aircargo.authservice.application.command;

import com.aircargo.authservice.domain.model.PasswordResetToken;
import com.aircargo.authservice.domain.repository.PasswordResetTokenRepository;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

public class PasswordResetCommandHandler {

    public static final int EXPIRY_MINUTES = 15;

    private final PasswordResetTokenRepository repository;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetCommandHandler(PasswordResetTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String create(UUID userId) {
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

        for (PasswordResetToken pending : repository.findByUserId(userId)) {
            pending.setUsedAt(OffsetDateTime.now());
        }
        PasswordResetToken entity = new PasswordResetToken();
        entity.setUserId(userId);
        entity.setTokenHash(sha256Hex(token));
        entity.setExpiresAt(OffsetDateTime.now().plusMinutes(EXPIRY_MINUTES));
        repository.save(entity);
        return token;
    }

    @Transactional
    public void markUsed(PasswordResetToken token) {
        token.setUsedAt(OffsetDateTime.now());
        repository.save(token);
    }

    public static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
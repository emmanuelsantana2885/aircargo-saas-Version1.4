package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.MfaRecoveryCode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MfaRecoveryCodeRepository {
    MfaRecoveryCode save(MfaRecoveryCode code);
    Optional<MfaRecoveryCode> findById(UUID id);
    Optional<MfaRecoveryCode> findByCodeHash(String codeHash);
    List<MfaRecoveryCode> findByUserId(UUID userId);
    void deleteById(UUID id);
    void deleteByUserId(UUID userId);
    void deleteUsedCodes();
    long countByUserId(UUID userId);
}

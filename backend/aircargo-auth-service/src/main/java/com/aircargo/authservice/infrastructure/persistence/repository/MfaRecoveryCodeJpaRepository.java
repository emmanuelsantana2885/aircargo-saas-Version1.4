package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.MfaRecoveryCodeJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MfaRecoveryCodeJpaRepository extends JpaRepository<MfaRecoveryCodeJpaEntity, UUID> {

    List<MfaRecoveryCodeJpaEntity> findByUserIdAndUsedAtIsNull(UUID userId);

    Optional<MfaRecoveryCodeJpaEntity> findByCodeHashAndUsedAtIsNull(String codeHash);

    void deleteByUserId(UUID userId);

    long countByUserId(UUID userId);

    @Modifying
    @Query("DELETE FROM MfaRecoveryCodeJpaEntity c WHERE c.usedAt IS NOT NULL")
    int deleteUsedCodes();
}

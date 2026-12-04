package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.AppUserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppUserJpaRepository extends JpaRepository<AppUserJpaEntity, UUID> {
    List<AppUserJpaEntity> findByRole(com.aircargo.authservice.domain.model.UserRole role);

    List<AppUserJpaEntity> findByAirlineId(UUID airlineId);
    Optional<AppUserJpaEntity> findByEmail(String email);
    boolean existsByEmail(String email);
    List<AppUserJpaEntity> findBySitesId(UUID siteId);

    /** Revoca las sesiones de todos los usuarios con MFA habilitado (reinicio de política). */
    @Modifying
    @Query("update AppUserJpaEntity u set u.tokensValidFrom = :validFrom where u.mfaEnabled = true")
    int revokeSessionsForMfaUsers(OffsetDateTime validFrom);
}

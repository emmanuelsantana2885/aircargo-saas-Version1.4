package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.AppUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de repositorio para AppUser.
 * Define el contrato de persistencia para usuarios del dominio.
 */
public interface AppUserRepository {

    AppUser save(AppUser user);

    Optional<AppUser> findById(UUID id);

    Optional<AppUser> findByEmail(String email);

    List<AppUser> findAll();

    List<AppUser> findAllByIds(List<UUID> ids);

    List<AppUser> findByAirlineId(UUID airlineId);

    List<AppUser> findByRole(String role);

    List<AppUser> findBySiteId(UUID siteId);

    /** Adelanta tokens_valid_from de todos los usuarios con MFA (reinicio de política). */
    int revokeSessionsForMfaUsers(java.time.OffsetDateTime validFrom);

    boolean existsByEmail(String email);

    void deleteById(UUID id);

    long count();
}

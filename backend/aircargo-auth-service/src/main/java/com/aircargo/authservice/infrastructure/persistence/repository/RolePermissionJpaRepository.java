package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.RolePermissionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RolePermissionJpaRepository extends JpaRepository<RolePermissionJpaEntity, UUID> {
    List<RolePermissionJpaEntity> findByRole(String role);
    List<RolePermissionJpaEntity> findByRoleAndCanAccessTrue(String role);
    Optional<RolePermissionJpaEntity> findByRoleAndViewPermissionCode(String role, String viewCode);
    void deleteByRole(String role);
    boolean existsByRoleAndViewPermissionCodeAndCanAccessTrue(String role, String viewCode);
}

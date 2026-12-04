package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.RolePermission;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de los permisos por rol y vista. */
public interface RolePermissionRepository {

    RolePermission save(RolePermission permission);

    List<RolePermission> saveAll(List<RolePermission> permissions);

    Optional<RolePermission> findById(UUID id);

    List<RolePermission> findAll();

    List<RolePermission> findByRole(String role);

    List<RolePermission> findByRoleAndCanAccessTrue(String role);

    Optional<RolePermission> findByRoleAndViewCode(String role, String viewCode);

    boolean existsByRoleAndViewCodeAndCanAccessTrue(String role, String viewCode);

    void deleteByRole(String role);

    long count();
}

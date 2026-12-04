package com.aircargo.authservice.application.query;

import com.aircargo.authservice.application.dto.RolePermissionDTO;
import com.aircargo.authservice.application.dto.ViewPermissionDTO;
import com.aircargo.authservice.domain.model.RolePermission;
import com.aircargo.authservice.domain.model.ViewPermission;
import com.aircargo.authservice.domain.repository.RolePermissionRepository;
import com.aircargo.authservice.domain.repository.ViewPermissionRepository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Lado QUERY de role/permission (paso 2 CQRS): lecturas, sin mutaciones.
 */
public class RolePermissionQueryService {

    private final RolePermissionRepository rolePermissionRepository;
    private final ViewPermissionRepository viewPermissionRepository;

    public RolePermissionQueryService(RolePermissionRepository rolePermissionRepository,
                                      ViewPermissionRepository viewPermissionRepository) {
        this.rolePermissionRepository = rolePermissionRepository;
        this.viewPermissionRepository = viewPermissionRepository;
    }

    public List<ViewPermissionDTO> getAllViews() {
        return viewPermissionRepository.findAll().stream()
                .map(ViewPermissionDTO::fromEntity)
                .collect(Collectors.toList());
    }

    public List<RolePermissionDTO> getAllRolesWithPermissions() {
        List<ViewPermission> allViews = viewPermissionRepository.findAll();
        List<RolePermission> allRolePerms = rolePermissionRepository.findAll();

        Map<UUID, String> viewCodeById = allViews.stream()
            .collect(Collectors.toMap(ViewPermission::getId, ViewPermission::getCode));

        Map<String, Map<String, Boolean>> roleViewMap = new HashMap<>();
        for (RolePermission rp : allRolePerms) {
            String code = viewCodeById.get(rp.getViewPermissionId());
            if (code == null) continue;
            roleViewMap
                .computeIfAbsent(rp.getRole(), k -> new HashMap<>())
                .put(code, rp.getCanAccess());
        }

        List<String> roles = Arrays.asList(
            "READ_ONLY", "WAREHOUSE_ASSISTANT", "OPERATIONS", "TRAFFIC",
            "LOAD_PLANNER", "ADMIN", "SUPER_USER"
        );

        List<RolePermissionDTO> result = new ArrayList<>();
        for (String role : roles) {
            Map<String, Boolean> permMap = roleViewMap.getOrDefault(role, new HashMap<>());
            List<RolePermissionDTO.ViewAccessDTO> views = allViews.stream()
                .map(v -> RolePermissionDTO.ViewAccessDTO.builder()
                    .viewCode(v.getCode())
                    .viewName(v.getName())
                    .viewDescription(v.getDescription())
                    .category(v.getCategory())
                    .canAccess(permMap.getOrDefault(v.getCode(), false))
                    .build())
                .collect(Collectors.toList());
            result.add(RolePermissionDTO.builder()
                .role(role)
                .views(views)
                .build());
        }
        return result;
    }

    public RolePermissionDTO getRolePermissions(String role) {
        List<ViewPermission> allViews = viewPermissionRepository.findAll();
        List<RolePermission> rolePerms = rolePermissionRepository.findByRole(role);
        Map<UUID, String> codeById = allViews.stream()
            .collect(Collectors.toMap(ViewPermission::getId, ViewPermission::getCode));
        Set<String> accessibleViews = rolePerms.stream()
            .filter(RolePermission::isGranted)
            .map(rp -> codeById.get(rp.getViewPermissionId()))
            .filter(java.util.Objects::nonNull)
            .collect(Collectors.toSet());

        List<RolePermissionDTO.ViewAccessDTO> views = allViews.stream()
            .map(v -> RolePermissionDTO.ViewAccessDTO.builder()
                .viewCode(v.getCode())
                .viewName(v.getName())
                .viewDescription(v.getDescription())
                .category(v.getCategory())
                .canAccess(accessibleViews.contains(v.getCode()))
                .build())
            .collect(Collectors.toList());

        return RolePermissionDTO.builder()
            .role(role)
            .views(views)
            .build();
    }
}
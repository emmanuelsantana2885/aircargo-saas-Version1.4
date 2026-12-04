package com.aircargo.authservice.application.command;

import com.aircargo.authservice.application.dto.RolePermissionBulkUpdateRequest;
import com.aircargo.authservice.application.dto.ViewPermissionDTO;
import com.aircargo.authservice.domain.model.RolePermission;
import com.aircargo.authservice.domain.model.ViewPermission;
import com.aircargo.authservice.domain.repository.RolePermissionRepository;
import com.aircargo.authservice.domain.repository.ViewPermissionRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Command handler for role/permission writes (CQRS write side).
 */
public class RolePermissionCommandHandler {

    private final RolePermissionRepository rolePermissionRepository;
    private final ViewPermissionRepository viewPermissionRepository;

    public RolePermissionCommandHandler(RolePermissionRepository rolePermissionRepository,
                                       ViewPermissionRepository viewPermissionRepository) {
        this.rolePermissionRepository = rolePermissionRepository;
        this.viewPermissionRepository = viewPermissionRepository;
    }

    @Transactional
    public void updateRolePermissions(String role, RolePermissionBulkUpdateRequest request) {
        rolePermissionRepository.deleteByRole(role);

        if (request.getPermissions() == null) return;

        for (Map.Entry<String, Boolean> entry : request.getPermissions().entrySet()) {
            String viewCode = entry.getKey();
            Boolean canAccess = entry.getValue();
            if (canAccess == null || !canAccess) continue;

            ViewPermission view = viewPermissionRepository.findByViewName(viewCode)
                    .orElse(null);
            if (view == null) continue;

            RolePermission rp = new RolePermission(null, role, view.getId(), true);
            rolePermissionRepository.save(rp);
        }
    }

    @Transactional
    public ViewPermissionDTO createView(ViewPermissionDTO dto) {
        if (viewPermissionRepository.existsByViewName(dto.getCode())) {
            throw new IllegalArgumentException("Ya existe una vista con el codigo: " + dto.getCode());
        }
        ViewPermission entity = new ViewPermission();
        entity.setCode(dto.getCode());
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        entity.setCategory(dto.getCategory());
        entity.setIsActive(dto.getIsActive() != null ? dto.getIsActive() : true);
        ViewPermission saved = viewPermissionRepository.save(entity);
        return ViewPermissionDTO.fromEntity(saved);
    }

    @Transactional
    public ViewPermissionDTO updateView(UUID id, ViewPermissionDTO dto) {
        return viewPermissionRepository.findById(id)
                .map(existing -> {
                    existing.setCode(dto.getCode());
                    existing.setName(dto.getName());
                    existing.setDescription(dto.getDescription());
                    existing.setCategory(dto.getCategory());
                    existing.setIsActive(dto.getIsActive());
                    return viewPermissionRepository.save(existing);
                })
                .map(ViewPermissionDTO::fromEntity)
                .orElseThrow(() -> new IllegalArgumentException("Vista no encontrada: " + id));
    }

    @Transactional
    public void deleteView(UUID id) {
        if (viewPermissionRepository.findById(id).isEmpty()) {
            throw new IllegalArgumentException("Vista no encontrada: " + id);
        }
        rolePermissionRepository.findAll().stream()
                .filter(rp -> id.equals(rp.getViewPermissionId()))
                .forEach(rp -> rolePermissionRepository.deleteByRole(rp.getRole()));
        viewPermissionRepository.deleteById(id);
    }
}
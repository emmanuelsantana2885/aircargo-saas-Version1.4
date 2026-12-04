package com.aircargo.authservice.infrastructure.web;

import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.authservice.application.dto.RolePermissionBulkUpdateRequest;
import com.aircargo.authservice.application.dto.RolePermissionDTO;
import com.aircargo.authservice.application.dto.ViewPermissionDTO;
import com.aircargo.authservice.application.service.AuditService;
import com.aircargo.authservice.application.query.RolePermissionQueryService;
import com.aircargo.authservice.application.command.RolePermissionCommandHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/role-permissions")
public class RolePermissionController {

    private final RolePermissionQueryService queryService;
    private final RolePermissionCommandHandler commandHandler;
    private final AuditService auditService;

    public RolePermissionController(RolePermissionQueryService queryService,
                                   RolePermissionCommandHandler commandHandler,
                                   AuditService auditService) {
        this.queryService = queryService;
        this.commandHandler = commandHandler;
        this.auditService = auditService;
    }

    @GetMapping("/views")
    public List<ViewPermissionDTO> getAllViews() {
        return queryService.getAllViews();
    }

    @GetMapping
    public List<RolePermissionDTO> getAllRolesWithPermissions() {
        return queryService.getAllRolesWithPermissions();
    }

    @GetMapping("/{role}")
    public RolePermissionDTO getRolePermissions(@PathVariable String role) {
        return queryService.getRolePermissions(role);
    }

    @PutMapping("/{role}")
    public ResponseEntity<Void> updateRolePermissions(@PathVariable String role,
                                                       @RequestBody RolePermissionBulkUpdateRequest request,
                                                       @AuthenticationPrincipal UserPrincipal principal,
                                                       HttpServletRequest httpRequest) {
        commandHandler.updateRolePermissions(role, request);
        if (principal != null) {
            auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                    "UPDATE", "ROLE_PERMISSION", role,
                    "{\"permissions\":" + (request.getPermissions() != null ?
                        request.getPermissions().toString() : "{}") + "}",
                    httpRequest.getRemoteAddr());
        }
        return ResponseEntity.ok().build();
    }

    @PostMapping("/views")
    public ResponseEntity<ViewPermissionDTO> createView(@Valid @RequestBody ViewPermissionDTO dto,
                                                          @AuthenticationPrincipal UserPrincipal principal,
                                                          HttpServletRequest request) {
        ViewPermissionDTO created = commandHandler.createView(dto);
        if (principal != null) {
            auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                    "CREATE", "VIEW_PERMISSION", created.getId().toString(),
                    "{\"code\":\"" + dto.getCode() + "\",\"name\":\"" + dto.getName() + "\"}",
                    request.getRemoteAddr());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/views/{id}")
    public ResponseEntity<ViewPermissionDTO> updateView(@PathVariable UUID id,
                                                          @Valid @RequestBody ViewPermissionDTO dto,
                                                          @AuthenticationPrincipal UserPrincipal principal,
                                                          HttpServletRequest request) {
        ViewPermissionDTO updated = commandHandler.updateView(id, dto);
        if (principal != null) {
            auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                    "UPDATE", "VIEW_PERMISSION", id.toString(),
                    "{\"code\":\"" + dto.getCode() + "\",\"name\":\"" + dto.getName() + "\"}",
                    request.getRemoteAddr());
        }
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/views/{id}")
    public ResponseEntity<Void> deleteView(@PathVariable UUID id,
                                            @AuthenticationPrincipal UserPrincipal principal,
                                            HttpServletRequest request) {
        commandHandler.deleteView(id);
        if (principal != null) {
            auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                    "DELETE", "VIEW_PERMISSION", id.toString(), null,
                    request.getRemoteAddr());
        }
        return ResponseEntity.noContent().build();
    }
}

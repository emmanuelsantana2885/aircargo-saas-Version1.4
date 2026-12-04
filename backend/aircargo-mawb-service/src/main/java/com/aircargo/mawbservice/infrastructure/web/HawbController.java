package com.aircargo.mawbservice.infrastructure.web;

import com.aircargo.common.auth.AirlineScope;
import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.mawbservice.application.dto.HawbDTO;
import com.aircargo.mawbservice.application.usecase.HawbUseCase;
import com.aircargo.common.audit.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/hawbs")
public class HawbController {

    private final HawbUseCase hawbUseCase;
    private final AuditService auditService;

    public HawbController(HawbUseCase hawbUseCase, AuditService auditService) {
        this.hawbUseCase = hawbUseCase;
        this.auditService = auditService;
    }

    @GetMapping("/mawb/{mawbId}")
    public List<HawbDTO> getByMawb(@PathVariable UUID mawbId,
                                   @AuthenticationPrincipal UserPrincipal principal) {
        return hawbUseCase.getByMawbId(mawbId).stream()
                .filter(dto -> AirlineScope.canAccess(principal, dto.getAirlineId()))
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<HawbDTO> getById(@PathVariable UUID id,
                                           @AuthenticationPrincipal UserPrincipal principal) {
        return hawbUseCase.getById(id)
                .filter(dto -> AirlineScope.canAccess(principal, dto.getAirlineId()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/number/{hawbNumber}")
    public ResponseEntity<HawbDTO> getByHawbNumber(@PathVariable String hawbNumber,
                                                   @AuthenticationPrincipal UserPrincipal principal) {
        return hawbUseCase.getByHawbNumber(hawbNumber)
                .filter(dto -> AirlineScope.canAccess(principal, dto.getAirlineId()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private boolean canAccessHawb(UUID id, UserPrincipal principal) {
        return hawbUseCase.getById(id)
                .map(dto -> AirlineScope.canAccess(principal, dto.getAirlineId()))
                .orElse(false);
    }

    @PostMapping
    public ResponseEntity<HawbDTO> create(@Valid @RequestBody HawbDTO dto,
                                           @AuthenticationPrincipal UserPrincipal principal,
                                           HttpServletRequest request) {
        HawbDTO created = hawbUseCase.create(dto);
        auditService.log(
                principal != null ? principal.getUserIdAsUuid() : null,
                principal != null ? principal.email() : "system",
                principal != null ? principal.fullName() : "system",
                "CREATE", "HAWB", created.getId().toString(),
                "{\"hawbNumber\":\"" + created.getHawbNumber() + "\"}", request.getRemoteAddr()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<HawbDTO> update(@PathVariable UUID id, @Valid @RequestBody HawbDTO dto,
                                           @AuthenticationPrincipal UserPrincipal principal,
                                           HttpServletRequest request) {
        if (!canAccessHawb(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        return hawbUseCase.update(id, dto)
                .map(updated -> {
                    auditService.log(
                            principal != null ? principal.getUserIdAsUuid() : null,
                            principal != null ? principal.email() : "system",
                            principal != null ? principal.fullName() : "system",
                            "UPDATE", "HAWB", id.toString(),
                            "{\"hawbNumber\":\"" + updated.getHawbNumber() + "\"}", request.getRemoteAddr()
                    );
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest request) {
        if (!canAccessHawb(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        boolean deleted = hawbUseCase.delete(id);
        if (!deleted) return ResponseEntity.notFound().build();
        auditService.log(
                principal != null ? principal.getUserIdAsUuid() : null,
                principal != null ? principal.email() : "system",
                principal != null ? principal.fullName() : "system",
                "DELETE", "HAWB", id.toString(), null, request.getRemoteAddr()
        );
        return ResponseEntity.noContent().build();
    }
}
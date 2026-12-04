package com.aircargo.authservice.infrastructure.web;

import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.authservice.application.dto.SiteDTO;
import com.aircargo.authservice.application.service.AuditService;
import com.aircargo.authservice.application.query.SiteQueryService;
import com.aircargo.authservice.application.command.SiteCommandHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sites")
public class SiteController {

    private final SiteCommandHandler siteCommand;
    private final SiteQueryService siteQuery;
    private final AuditService auditService;

    public SiteController(SiteCommandHandler siteCommand, SiteQueryService siteQuery, AuditService auditService) {
        this.siteCommand = siteCommand;
        this.siteQuery = siteQuery;
        this.auditService = auditService;
    }

    @GetMapping
    public List<SiteDTO> getAll() {
        return siteQuery.getAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<SiteDTO> getById(@PathVariable UUID id) {
        return siteQuery.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<SiteDTO> create(@Valid @RequestBody SiteDTO dto,
                                           @AuthenticationPrincipal UserPrincipal principal,
                                           HttpServletRequest request) {
        SiteDTO created = siteCommand.create(dto);
        if (principal != null) {
            auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                    "CREATE", "SITE", created.getId().toString(),
                    "{\"code\":\"" + dto.getCode() + "\",\"name\":\"" + dto.getName() + "\"}",
                    request.getRemoteAddr());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SiteDTO> update(@PathVariable UUID id, @Valid @RequestBody SiteDTO dto,
                                           @AuthenticationPrincipal UserPrincipal principal,
                                           HttpServletRequest request) {
        return siteCommand.update(id, dto)
                .map(updated -> {
                    if (principal != null) {
                        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                                "UPDATE", "SITE", id.toString(),
                                "{\"code\":\"" + dto.getCode() + "\",\"name\":\"" + dto.getName() + "\"}",
                                request.getRemoteAddr());
                    }
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                       @AuthenticationPrincipal UserPrincipal principal,
                                       HttpServletRequest request) {
        boolean removed = siteCommand.delete(id);
        if (!removed) return ResponseEntity.notFound().build();
        if (principal != null) {
            auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                    "DELETE", "SITE", id.toString(), null, request.getRemoteAddr());
        }
        return ResponseEntity.noContent().build();
    }
}

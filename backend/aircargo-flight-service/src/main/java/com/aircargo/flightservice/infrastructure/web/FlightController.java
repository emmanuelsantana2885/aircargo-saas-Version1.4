package com.aircargo.flightservice.infrastructure.web;

import com.aircargo.common.auth.AirlineScope;
import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.common.dto.PageResponse;
import com.aircargo.flightservice.application.dto.FlightDTO;
import com.aircargo.flightservice.application.command.FlightCommandHandler;
import com.aircargo.flightservice.application.query.FlightQueryService;
import com.aircargo.common.audit.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/flights")
public class FlightController {

    private final FlightQueryService flightQuery;
    private final FlightCommandHandler flightCommand;
    private final AuditService auditService;

    public FlightController(FlightQueryService flightQuery,
                            FlightCommandHandler flightCommand,
                            AuditService auditService) {
        this.flightQuery = flightQuery;
        this.flightCommand = flightCommand;
        this.auditService = auditService;
    }

    @GetMapping
    public PageResponse<FlightDTO> getAll(
            @RequestParam(required = false) UUID airlineId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String flightNumber,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        return flightQuery.getAll(AirlineScope.resolveAirlineId(principal, airlineId),
                date, status, flightNumber, page, size);
    }

    @GetMapping("/list")
    public List<FlightDTO> getAllList(
            @RequestParam(required = false) UUID airlineId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String flightNumber,
            @AuthenticationPrincipal UserPrincipal principal) {
        return flightQuery.getAll(AirlineScope.resolveAirlineId(principal, airlineId),
                date, status, flightNumber);
    }

    @GetMapping("/{id}")
    public ResponseEntity<FlightDTO> getById(@PathVariable UUID id,
                                             @AuthenticationPrincipal UserPrincipal principal) {
        return flightQuery.getById(id)
                .filter(dto -> AirlineScope.canAccess(principal, dto.getAirlineId()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private boolean canAccessFlight(UUID id, UserPrincipal principal) {
        return flightQuery.getById(id)
                .map(dto -> AirlineScope.canAccess(principal, dto.getAirlineId()))
                .orElse(false);
    }

    @PostMapping
    public ResponseEntity<FlightDTO> create(@Valid @RequestBody FlightDTO dto,
                                             @AuthenticationPrincipal UserPrincipal principal,
                                             HttpServletRequest request) {
        FlightDTO created = flightCommand.create(dto);
        if (principal != null) {
            auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                    "CREATE", "FLIGHT", created.getId().toString(),
                    "{\"flightNumber\":\"" + safe(created.getFlightNumber()) + "\",\"airlineId\":\"" + created.getAirlineId() + "\"}",
                    request.getRemoteAddr());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FlightDTO> update(@PathVariable UUID id, @Valid @RequestBody FlightDTO dto,
                                             @AuthenticationPrincipal UserPrincipal principal,
                                             HttpServletRequest request) {
        if (!canAccessFlight(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        return flightCommand.update(id, dto)
                .map(updated -> {
                    if (principal != null) {
                        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                                "UPDATE", "FLIGHT", id.toString(),
                                "{\"flightNumber\":\"" + safe(updated.getFlightNumber()) + "\"}",
                                request.getRemoteAddr());
                    }
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<FlightDTO> updateStatus(@PathVariable UUID id, @RequestBody String rawStatus,
                                                   @AuthenticationPrincipal UserPrincipal principal,
                                                   HttpServletRequest request) {
        String status;
        try {
            status = rawStatus.trim().toUpperCase();
        } catch (IllegalArgumentException e) {
            throw new org.springframework.http.converter.HttpMessageNotReadableException(
                    "Unknown flight status: " + rawStatus);
        }
        if (!canAccessFlight(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        return flightCommand.updateStatus(id, status)
                .map(updated -> {
                    if (principal != null) {
                        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                                "UPDATE_STATUS", "FLIGHT", id.toString(),
                                "{\"status\":\"" + status + "\"}",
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
        if (!canAccessFlight(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        boolean removed = flightCommand.delete(id);
        if (!removed) return ResponseEntity.notFound().build();
        if (principal != null) {
            auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                    "DELETE", "FLIGHT", id.toString(), null, request.getRemoteAddr());
        }
        return ResponseEntity.noContent().build();
    }

    private static String safe(String s) {
        return com.aircargo.common.util.TextUtil.safe(s);
    }
}

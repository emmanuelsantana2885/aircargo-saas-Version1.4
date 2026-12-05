package com.aircargo.uldservice.infrastructure.web;

import com.aircargo.common.auth.AirlineScope;
import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.common.dto.PageResponse;
import com.aircargo.common.idempotency.JdbcIdempotencyService;
import com.aircargo.common.idempotency.StoredResponse;
import com.aircargo.uldservice.application.dto.TransferRequest;
import com.aircargo.uldservice.application.dto.UldDTO;
import com.aircargo.uldservice.domain.model.UldStatus;
import com.aircargo.uldservice.application.command.UldCommandHandler;
import com.aircargo.uldservice.application.query.UldQueryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/ulds")
public class UldController {

    private final UldQueryService uldQueryService;
    private final UldCommandHandler uldCommandHandler;
    private final JdbcIdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public UldController(UldQueryService uldQueryService,
                         UldCommandHandler uldCommandHandler,
                         JdbcIdempotencyService idempotencyService,
                         ObjectMapper objectMapper) {
        this.uldQueryService = uldQueryService;
        this.uldCommandHandler = uldCommandHandler;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public List<UldDTO> getAll(
            @RequestParam(required = false) UUID airlineId,
            @RequestParam(required = false) UUID flightId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return uldQueryService.getAll(AirlineScope.resolveAirlineId(principal, airlineId), flightId);
    }

    @GetMapping(params = {"page", "size"})
    public PageResponse<UldDTO> getAllPaginated(
            @RequestParam(required = false) UUID airlineId,
            @RequestParam(required = false) UUID flightId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        return uldQueryService.getAll(AirlineScope.resolveAirlineId(principal, airlineId), flightId, page, size);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UldDTO> getById(@PathVariable UUID id,
                                          @AuthenticationPrincipal UserPrincipal principal) {
        return uldQueryService.getById(id)
                .filter(dto -> AirlineScope.canAccess(principal, dto.getAirlineId()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** 404 (no 403) para no revelar la existencia de ULDs de otra aerolínea. */
    private boolean canAccessUld(UUID id, UserPrincipal principal) {
        return uldQueryService.getById(id)
                .map(dto -> AirlineScope.canAccess(principal, dto.getAirlineId()))
                .orElse(false);
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody UldDTO dto,
                                    @AuthenticationPrincipal UserPrincipal principal,
                                    HttpServletRequest request,
                                    @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyHeader) {
        String key = JdbcIdempotencyService.normalize(idempotencyHeader);
        Optional<StoredResponse> replayed = idempotencyService.replay(key);
        if (replayed.isPresent()) {
            return replayResponse(replayed.get());
        }
        if (!idempotencyService.claim(key, "ulds/create")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Operation in progress with the same Idempotency-Key"));
        }
        try {
            UldDTO created = uldCommandHandler.create(dto);
            idempotencyService.complete(key, HttpStatus.CREATED.value(), toJson(created));
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (RuntimeException e) {
            idempotencyService.release(key);
            throw e;
        }
    }

    private ResponseEntity<String> replayResponse(StoredResponse stored) {
        return ResponseEntity.status(stored.status())
                .contentType(MediaType.APPLICATION_JSON)
                .body(stored.body());
    }

    private String toJson(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Unable to store idempotent response", e);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<UldDTO> update(@PathVariable UUID id, @Valid @RequestBody UldDTO dto,
                                          @AuthenticationPrincipal UserPrincipal principal,
                                          HttpServletRequest request) {
        if (!canAccessUld(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        return uldCommandHandler.update(id, dto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}")
    public ResponseEntity<UldDTO> patch(@PathVariable UUID id, @RequestBody Map<String, Object> fields,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest request) {
        return uldQueryService.getById(id)
                .filter(existing -> AirlineScope.canAccess(principal, existing.getAirlineId()))
                .map(existing -> {
                    UldDTO dto = new UldDTO();
                    if (fields.containsKey("position")) dto.setPosition((String) fields.get("position"));
                    if (fields.containsKey("uldNumber")) dto.setUldNumber((String) fields.get("uldNumber"));
                    if (fields.containsKey("uldType")) dto.setUldType((String) fields.get("uldType"));
                    if (fields.containsKey("sealNumber")) dto.setSealNumber((String) fields.get("sealNumber"));
                    if (fields.containsKey("status")) dto.setStatus(UldStatus.valueOf((String) fields.get("status")));
                    if (fields.containsKey("config")) dto.setConfig((String) fields.get("config"));
                    if (fields.containsKey("notes")) dto.setNotes((String) fields.get("notes"));
                    if (fields.containsKey("flightId")) {
                        String fid = (String) fields.get("flightId");
                        dto.setFlightId(fid != null && !"null".equals(fid) ? UUID.fromString(fid) : null);
                    }
                    if (fields.containsKey("tareLbs") && fields.get("tareLbs") instanceof Number n) {
                        dto.setTareLbs(new BigDecimal(n.toString()));
                    }
                    if (fields.containsKey("grossWeightLbs") && fields.get("grossWeightLbs") instanceof Number n) {
                        dto.setGrossWeightLbs(new BigDecimal(n.toString()));
                    }
                    return uldCommandHandler.update(id, dto, false);
                })
                .flatMap(opt -> opt)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/flight")
    public ResponseEntity<?> assignFlight(@PathVariable UUID id, @RequestBody Map<String, String> body,
                                           @AuthenticationPrincipal UserPrincipal principal,
                                           HttpServletRequest request) {
        if (!canAccessUld(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        String flightIdStr = body.get("flightId");
        try {
            UUID flightId = (flightIdStr == null || flightIdStr.isBlank() || "null".equalsIgnoreCase(flightIdStr))
                    ? null : UUID.fromString(flightIdStr);
            UldDTO updated = uldCommandHandler.assignFlight(id, flightId);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getClass().getSimpleName() + ": " + e.getMessage()));
        }
    }

    @PostMapping("/{id}/release")
    public ResponseEntity<?> releaseFromFlight(@PathVariable UUID id,
                                               @AuthenticationPrincipal UserPrincipal principal,
                                               HttpServletRequest request) {
        if (!canAccessUld(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        try {
            UldDTO updated = uldCommandHandler.assignFlight(id, null);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getClass().getSimpleName() + ": " + e.getMessage()));
        }
    }

    @PostMapping("/flight/{flightId}/dispatch")
    public ResponseEntity<Map<String, Object>> dispatchFlight(@PathVariable UUID flightId,
                                                              @AuthenticationPrincipal UserPrincipal principal,
                                                              HttpServletRequest request) {
        int count = uldCommandHandler.dispatchFlight(flightId);
        return ResponseEntity.ok(Map.of("success", true, "flightId", flightId, "dispatched", count));
    }

    @PostMapping("/flight/{flightId}/recover")
    public ResponseEntity<Map<String, Object>> recoverFlight(@PathVariable UUID flightId,
                                                             @AuthenticationPrincipal UserPrincipal principal,
                                                             HttpServletRequest request) {
        int count = uldCommandHandler.recoverFlight(flightId);
        return ResponseEntity.ok(Map.of("success", true, "flightId", flightId, "recovered", count));
    }

    @PostMapping("/{uldId}/transfer")
    public ResponseEntity<?> transferUld(@PathVariable UUID uldId, @Valid @RequestBody TransferRequest transferRequest,
                                          @AuthenticationPrincipal UserPrincipal principal,
                                          HttpServletRequest request) {
        if (transferRequest.getDestinationFlightId() == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "destinationFlightId is required"));
        }
        if (transferRequest.getReason() == null || transferRequest.getReason().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "reason is required for transfer"));
        }
        try {
            UldDTO result = uldCommandHandler.transferUld(uldId, transferRequest.getDestinationFlightId(), transferRequest.getReason());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getClass().getSimpleName() + ": " + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest request) {
        if (!canAccessUld(id, principal)) {
            return ResponseEntity.notFound().build();
        }
        boolean removed = uldCommandHandler.delete(id);
        if (!removed) return ResponseEntity.notFound().build();
        return ResponseEntity.noContent().build();
    }
}

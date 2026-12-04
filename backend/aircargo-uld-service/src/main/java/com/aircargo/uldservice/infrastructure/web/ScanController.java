package com.aircargo.uldservice.infrastructure.web;

import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.common.idempotency.JdbcIdempotencyService;
import com.aircargo.common.idempotency.StoredResponse;
import com.aircargo.uldservice.application.dto.ScanLookupDTO;
import com.aircargo.uldservice.application.dto.ScanPieceRequest;
import com.aircargo.uldservice.application.dto.ScanPieceResult;
import com.aircargo.uldservice.domain.repository.UldRepository;
import com.aircargo.uldservice.application.usecase.ScanUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/scan")
public class ScanController {

    private final ScanUseCase scanService;
    private final ScanEventListener scanEventListener;
    private final UldRepository uldRepository;
    private final ObjectMapper objectMapper;
    private final JdbcIdempotencyService idempotencyService;

    public ScanController(ScanUseCase scanService,
                          ScanEventListener scanEventListener,
                          UldRepository uldRepository,
                          ObjectMapper objectMapper,
                          JdbcIdempotencyService idempotencyService) {
        this.scanService = scanService;
        this.scanEventListener = scanEventListener;
        this.uldRepository = uldRepository;
        this.objectMapper = objectMapper;
        this.idempotencyService = idempotencyService;
    }

    @GetMapping(value = "/events/{flightId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(@PathVariable UUID flightId) {
        return scanEventListener.register(flightId);
    }

    @GetMapping("/lookup")
    public ResponseEntity<?> lookup(@RequestParam String code,
                                    @RequestParam(required = false) UUID uldId) {
        ScanLookupDTO result = scanService.lookup(code, uldId);
        if (result == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Código no reconocido: " + code));
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/piece")
    public ResponseEntity<?> registerPiece(@Valid @RequestBody ScanPieceRequest request,
                                           @AuthenticationPrincipal UserPrincipal principal,
                                           HttpServletRequest httpRequest,
                                           @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyHeader) {
        // Fase 2.2 — reintentar el mismo escaneo no suma una segunda pieza al ULD.
        String key = JdbcIdempotencyService.normalize(idempotencyHeader);
        Optional<StoredResponse> replayed = idempotencyService.replay(key);
        if (replayed.isPresent()) {
            return ResponseEntity.status(replayed.get().status())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(replayed.get().body());
        }
        if (!idempotencyService.claim(key, "scan/piece")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("success", false, "error", "Escaneo en curso con la misma Idempotency-Key"));
        }
        try {
            UUID scannedBy = principal != null ? principal.getUserIdAsUuid() : null;
            ScanPieceResult result = scanService.registerPiece(request, scannedBy);

            if (result.isSuccess()) {
                uldRepository.findById(request.getUldId()).ifPresent(uld -> {
                    if (uld.getFlightId() != null) {
                        try {
                            scanEventListener.broadcastScanEvent(
                                    uld.getFlightId(),
                                    "piece-scanned",
                                    objectMapper.writeValueAsString(result));
                        } catch (Exception ignored) {}
                    }
                });
            }

            idempotencyService.complete(key, HttpStatus.OK.value(), safeJson(result));
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            idempotencyService.release(key);
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        } catch (RuntimeException e) {
            idempotencyService.release(key);
            throw e;
        }
    }

    /** El guardado de la respuesta nunca debe tumbar un escaneo ya aplicado. */
    private String safeJson(ScanPieceResult result) {
        try {
            return objectMapper.writeValueAsString(result);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            return "{}";
        }
    }

    @DeleteMapping("/piece/last")
    public ResponseEntity<?> undoLastPiece(@RequestParam UUID uldId,
                                           @RequestParam UUID mawbId) {
        boolean removed = scanService.undoLastPiece(uldId, mawbId);
        if (!removed) {
            return ResponseEntity.badRequest().body(Map.of("error", "No hay piezas para deshacer"));
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "Última pieza removida"));
    }
}

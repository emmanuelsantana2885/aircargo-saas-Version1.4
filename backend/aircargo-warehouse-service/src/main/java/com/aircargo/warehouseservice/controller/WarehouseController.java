package com.aircargo.warehouseservice.controller;

import com.aircargo.warehouseservice.dto.ReceiptPieceDTO;
import com.aircargo.warehouseservice.dto.WarehouseReceiptDTO;
import com.aircargo.warehouseservice.service.WarehouseReceiptService;
import com.aircargo.warehouseservice.service.WarehouseService;
import com.aircargo.common.audit.AuditService;
import com.aircargo.common.auth.AirlineScope;
import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.common.idempotency.JdbcIdempotencyService;
import com.aircargo.common.idempotency.StoredResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/receipts")
public class WarehouseController {

    private final WarehouseService warehouseService;
    private final WarehouseReceiptService receiptService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final JdbcIdempotencyService idempotencyService;

    public WarehouseController(WarehouseService warehouseService,
                               WarehouseReceiptService receiptService,
                               AuditService auditService,
                               ObjectMapper objectMapper,
                               JdbcIdempotencyService idempotencyService) {
        this.warehouseService = warehouseService;
        this.receiptService = receiptService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.idempotencyService = idempotencyService;
    }

    @PostMapping("/emit")
    public ResponseEntity<?> emitReceipt(@Valid @RequestBody WarehouseReceiptDTO dto,
                                         @AuthenticationPrincipal UserPrincipal principal,
                                         HttpServletRequest request,
                                         @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyHeader) {
        // Fase 2.2 — un reintento de la MISMA emisión devuelve la respuesta original
        // en vez de crear un segundo recibo (con su evento y sus notificaciones).
        String key = JdbcIdempotencyService.normalize(idempotencyHeader);
        Optional<StoredResponse> replayed = idempotencyService.replay(key);
        if (replayed.isPresent()) {
            return replayResponse(replayed.get());
        }
        if (!idempotencyService.claim(key, "warehouse/receipts/emit")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Operación en curso con la misma Idempotency-Key"));
        }
        try {
            WarehouseReceiptDTO created = warehouseService.emitReceipt(dto, principal, request);
            auditService.log(
                    principal != null ? principal.getUserIdAsUuid() : null,
                    principal != null ? principal.email() : "system",
                    principal != null ? principal.fullName() : "system",
                    "RECEIPT_EMIT", "RECEIPT", created.getId().toString(),
                    "{\"mawbId\":\"" + created.getMawbId() + "\"}",
                    request.getRemoteAddr()
            );
            idempotencyService.complete(key, HttpStatus.CREATED.value(), toJson(created));
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (RuntimeException e) {
            // Si falló, se libera la clave: el operador puede corregir y reintentar.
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
            throw new IllegalStateException("No se pudo guardar la respuesta idempotente", e);
        }
    }

    @PostMapping("/draft")
    public ResponseEntity<WarehouseReceiptDTO> saveDraft(@Valid @RequestBody WarehouseReceiptDTO dto,
                                                          @AuthenticationPrincipal UserPrincipal principal,
                                                          HttpServletRequest request) {
        WarehouseReceiptDTO draft = warehouseService.saveDraft(dto, principal, request);
        auditService.log(
                principal != null ? principal.getUserIdAsUuid() : null,
                principal != null ? principal.email() : "system",
                principal != null ? principal.fullName() : "system",
                "RECEIPT_DRAFT", "RECEIPT", draft.getId().toString(),
                "{\"mawbId\":\"" + draft.getMawbId() + "\"}",
                request.getRemoteAddr()
        );
        return ResponseEntity.ok(draft);
    }

    @PutMapping("/{receiptId}")
    public ResponseEntity<WarehouseReceiptDTO> updateReceipt(@PathVariable UUID receiptId,
                                                               @Valid @RequestBody WarehouseReceiptDTO dto,
                                                               @AuthenticationPrincipal UserPrincipal principal,
                                                               HttpServletRequest request) {
        if (!canAccessReceipt(receiptId, principal)) {
            return ResponseEntity.notFound().build();
        }
        Optional<WarehouseReceiptDTO> updated = warehouseService.updateReceipt(receiptId, dto, principal, request);
        if (updated.isPresent()) {
            auditService.log(
                    principal != null ? principal.getUserIdAsUuid() : null,
                    principal != null ? principal.email() : "system",
                    principal != null ? principal.fullName() : "system",
                    "RECEIPT_UPDATE", "RECEIPT", updated.get().getId().toString(),
                    "{\"actualKg\":" + (updated.get().getActualWeightKg() != null ? updated.get().getActualWeightKg() : "null") +
                            ",\"actualLbs\":" + (updated.get().getActualWeightLbs() != null ? updated.get().getActualWeightLbs() : "null") +
                            ",\"chargeableKg\":" + (updated.get().getChargeableWeightKg() != null ? updated.get().getChargeableWeightKg() : "null") +
                            ",\"chargeableLbs\":" + (updated.get().getChargeableWeightLbs() != null ? updated.get().getChargeableWeightLbs() : "null") + "}",
                    request.getRemoteAddr()
            );
            return ResponseEntity.ok(updated.get());
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/validate")
    public ResponseEntity<WarehouseReceiptDTO> validateReceipt(@Valid @RequestBody WarehouseReceiptDTO dto) {
        WarehouseReceiptDTO validated = warehouseService.validateReceipt(dto);
        return ResponseEntity.ok(validated);
    }

    @GetMapping("/{receiptId}/pieces")
    public ResponseEntity<List<ReceiptPieceDTO>> getPieces(@PathVariable UUID receiptId,
                                                           @AuthenticationPrincipal UserPrincipal principal) {
        if (!canAccessReceipt(receiptId, principal)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(warehouseService.getPieces(receiptId));
    }

    @GetMapping("/{receiptId}/supporting-docs")
    public ResponseEntity<String> getSupportingDocsJson(@PathVariable UUID receiptId,
                                                        @AuthenticationPrincipal UserPrincipal principal) {
        if (!canAccessReceipt(receiptId, principal)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(warehouseService.getSupportingDocsJson(receiptId));
    }

    @GetMapping("/{receiptId}/supporting-docs/html")
    public ResponseEntity<String> getSupportingDocsHtml(@PathVariable UUID receiptId,
                                                        @AuthenticationPrincipal UserPrincipal principal) {
        if (!canAccessReceipt(receiptId, principal)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(warehouseService.getSupportingDocsHtml(receiptId));
    }

    @GetMapping("/{receiptId}/supporting-docs/pdf")
    public ResponseEntity<byte[]> getSupportingDocsPdf(@PathVariable UUID receiptId,
                                                       @AuthenticationPrincipal UserPrincipal principal) {
        if (!canAccessReceipt(receiptId, principal)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(warehouseService.getSupportingDocsPdf(receiptId));
    }

    @GetMapping("/{receiptId}/export")
    public ResponseEntity<byte[]> exportReceipt(@PathVariable UUID receiptId,
                                                @AuthenticationPrincipal UserPrincipal principal) {
        if (!canAccessReceipt(receiptId, principal)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(warehouseService.exportReceipt(receiptId));
    }

    @GetMapping("/{receiptId}/export-url")
    public ResponseEntity<String> getExportUrl(@PathVariable UUID receiptId,
                                               @AuthenticationPrincipal UserPrincipal principal) {
        if (!canAccessReceipt(receiptId, principal)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(warehouseService.getExportUrl(receiptId));
    }

    @GetMapping("/{receiptId}/pdf")
    public ResponseEntity<byte[]> getReceiptPdf(@PathVariable UUID receiptId,
                                                @AuthenticationPrincipal UserPrincipal principal) {
        if (!canAccessReceipt(receiptId, principal)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(warehouseService.getReceiptPdf(receiptId));
    }

    /** 404 (no 403) para no revelar la existencia de recibos de otra aerolínea. */
    private boolean canAccessReceipt(UUID receiptId, UserPrincipal principal) {
        return receiptService.getById(receiptId)
                .map(r -> AirlineScope.canAccess(principal, r.getAirlineId()))
                .orElse(false);
    }
}
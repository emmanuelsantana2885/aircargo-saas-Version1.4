package com.aircargo.warehouseservice.infrastructure.web;

import com.aircargo.warehouseservice.application.dto.WarehouseReceiptDTO;
import com.aircargo.warehouseservice.application.usecase.ReceiptListingUseCase;
import com.aircargo.warehouseservice.application.command.WarehouseReceiptCommandHandler;
import com.aircargo.common.audit.AuditService;
import com.aircargo.common.auth.AirlineScope;
import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.common.dto.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/receipts")
public class WarehouseReceiptController {

    private final ReceiptListingUseCase receiptService;
    private final WarehouseReceiptCommandHandler warehouseCommand;
    private final AuditService auditService;

    public WarehouseReceiptController(ReceiptListingUseCase receiptService,
                                      WarehouseReceiptCommandHandler warehouseCommand,
                                      AuditService auditService) {
        this.receiptService = receiptService;
        this.warehouseCommand = warehouseCommand;
        this.auditService = auditService;
    }

    @GetMapping
    public List<WarehouseReceiptDTO> getAll(@RequestParam(required = false) OffsetDateTime since,
                                            @AuthenticationPrincipal UserPrincipal principal) {
        List<WarehouseReceiptDTO> receipts = since != null
                ? receiptService.getReceiptsSince(since)
                : receiptService.getAll();
        return receipts.stream()
                .filter(r -> AirlineScope.canAccess(principal, r.getAirlineId()))
                .toList();
    }

    /**
     * Variante paginada: solo se activa si el cliente envía page y size.
     * Sin esos parámetros, {@link #getAll(OffsetDateTime)} sigue devolviendo una
     * lista plana (compatibilidad con consumidores que esperan un array).
     */
    @GetMapping(params = {"page", "size"})
    public PageResponse<WarehouseReceiptDTO> getAllPaginated(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        PageResponse<WarehouseReceiptDTO> pageResult = receiptService.getAll(page, size);
        if (AirlineScope.isSystem(principal)) {
            return pageResult;
        }
        List<WarehouseReceiptDTO> visible = pageResult.getContent().stream()
                .filter(r -> AirlineScope.canAccess(principal, r.getAirlineId()))
                .toList();
        return PageResponse.of(visible, pageResult.getPage(), pageResult.getSize(), visible.size());
    }

    @GetMapping("/{id}")
    public ResponseEntity<WarehouseReceiptDTO> getById(@PathVariable UUID id,
                                                       @AuthenticationPrincipal UserPrincipal principal) {
        return receiptService.getById(id)
                .filter(r -> AirlineScope.canAccess(principal, r.getAirlineId()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<WarehouseReceiptDTO> create(@Valid @RequestBody WarehouseReceiptDTO dto,
                                                       @AuthenticationPrincipal UserPrincipal principal,
                                                       HttpServletRequest request) {
        WarehouseReceiptDTO created = warehouseCommand.emitReceipt(dto,
                principal != null ? principal.getUserIdAsUuid() : null,
                principal != null ? principal.fullName() : "system");
        auditService.log(
                principal != null ? principal.getUserIdAsUuid() : null,
                principal != null ? principal.email() : "system",
                principal != null ? principal.fullName() : "system",
                "RECEIPT_CREATE", "RECEIPT", created.getId().toString(),
                "{\"mawbId\":\"" + (created.getMawbId() != null ? created.getMawbId() : "") + "\"}",
                request.getRemoteAddr()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<WarehouseReceiptDTO> update(@PathVariable UUID id,
                                                       @Valid @RequestBody WarehouseReceiptDTO dto,
                                                       @AuthenticationPrincipal UserPrincipal principal,
                                                       HttpServletRequest request) {
        return warehouseCommand.updateReceipt(id, dto)
                .map(updated -> {
                    auditService.log(
                            principal != null ? principal.getUserIdAsUuid() : null,
                            principal != null ? principal.email() : "system",
                            principal != null ? principal.fullName() : "system",
                            "RECEIPT_UPDATE", "RECEIPT", updated.getId().toString(),
                            "{\"mawbId\":\"" + (updated.getMawbId() != null ? updated.getMawbId() : "") + "\"}",
                            request.getRemoteAddr()
                    );
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest request) {
        boolean exists = receiptService.getById(id).isPresent();
        if (!exists) return ResponseEntity.notFound().build();
        receiptService.delete(id);
        auditService.log(
                principal != null ? principal.getUserIdAsUuid() : null,
                principal != null ? principal.email() : "system",
                principal != null ? principal.fullName() : "system",
                "RECEIPT_DELETE", "RECEIPT", id.toString(),
                null,
                request.getRemoteAddr()
        );
        return ResponseEntity.noContent().build();
    }
}
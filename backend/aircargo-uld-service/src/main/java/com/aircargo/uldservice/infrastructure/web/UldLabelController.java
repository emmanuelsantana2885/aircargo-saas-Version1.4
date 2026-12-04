package com.aircargo.uldservice.infrastructure.web;

import com.aircargo.common.audit.AuditService;
import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.common.dto.LabelPrintRequest;
import com.aircargo.uldservice.application.port.PalletLabelPort;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/ulds/labels")
public class UldLabelController {

    private final PalletLabelPort palletLabelService;
    private final AuditService auditService;

    public UldLabelController(PalletLabelPort palletLabelService, AuditService auditService) {
        this.palletLabelService = palletLabelService;
        this.auditService = auditService;
    }

    @PostMapping
    public ResponseEntity<?> generate(@RequestBody LabelPrintRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      HttpServletRequest httpRequest) {
        try {
            boolean zpl = "ZPL".equalsIgnoreCase(request.getFormat());
            int count = countOf(request);
            if (zpl) {
                String zplData = palletLabelService.renderZpl(request);
                audit(principal, httpRequest, request.getTemplateId(), count, "ZPL");
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=PALLET_LABELS.zpl")
                        .contentType(MediaType.parseMediaType("application/octet-stream"))
                        .body(zplData.getBytes(StandardCharsets.UTF_8));
            }
            byte[] pdf = palletLabelService.renderPdf(request);
            audit(principal, httpRequest, request.getTemplateId(), count, "PDF");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=PALLET_LABELS.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(Map.of("success", false, "error", ex.getMessage()));
        }
    }

    private int countOf(LabelPrintRequest request) {
        return request.getIds() != null ? request.getIds().size() : 0;
    }

    private void audit(UserPrincipal principal, HttpServletRequest request,
                       java.util.UUID templateId, int count, String format) {
        String entityId = templateId != null ? templateId.toString() : "default";
        String details = "{\"count\":" + count + ",\"format\":\"" + format + "\"}";
        auditService.log(
                principal != null ? principal.getUserIdAsUuid() : null,
                principal != null ? principal.email() : "system",
                principal != null ? principal.fullName() : "system",
                "PRINT_PALLET_LABELS", "LABEL", entityId, details, request.getRemoteAddr()
        );
    }
}

package com.aircargo.mawbservice.infrastructure.web;

import com.aircargo.common.audit.AuditService;
import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.common.dto.LabelPrintRequest;
import com.aircargo.mawbservice.infrastructure.document.MawbLabelService;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/mawbs/labels")
public class MawbLabelController {

    private final MawbLabelService mawbLabelService;
    private final AuditService auditService;

    public MawbLabelController(MawbLabelService mawbLabelService, AuditService auditService) {
        this.mawbLabelService = mawbLabelService;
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
                String zplData = mawbLabelService.renderZpl(request);
                audit(principal, httpRequest, "PRINT_CARGO_LABELS", request.getTemplateId(), count, "ZPL");
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=MAWB_LABELS.zpl")
                        .contentType(MediaType.parseMediaType("application/octet-stream"))
                        .body(zplData.getBytes(StandardCharsets.UTF_8));
            }
            byte[] pdf = mawbLabelService.renderPdf(request);
            audit(principal, httpRequest, "PRINT_CARGO_LABELS", request.getTemplateId(), count, "PDF");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=MAWB_LABELS.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(Map.of("success", false, "error", ex.getMessage()));
        }
    }

    private int countOf(LabelPrintRequest request) {
        int ids = request.getIds() != null ? request.getIds().size() : 0;
        int awbs = request.getAwbNumbers() != null ? request.getAwbNumbers().size() : 0;
        return Math.max(ids, awbs);
    }

    private void audit(UserPrincipal principal, HttpServletRequest request, String action,
                       UUID templateId, int count, String format) {
        String entityId = templateId != null ? templateId.toString() : "default";
        String details = "{\"count\":" + count + ",\"format\":\"" + format + "\"}";
        auditService.log(
                principal != null ? principal.getUserIdAsUuid() : null,
                principal != null ? principal.email() : "system",
                principal != null ? principal.fullName() : "system",
                action, "LABEL", entityId, details, request.getRemoteAddr()
        );
    }
}
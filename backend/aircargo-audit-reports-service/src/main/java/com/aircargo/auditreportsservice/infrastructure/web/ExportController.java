package com.aircargo.auditreportsservice.infrastructure.web;

import com.aircargo.auditreportsservice.application.usecase.ExportQueryService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exports")
public class ExportController {

    private final ExportQueryService exportUseCase;

    public ExportController(ExportQueryService exportUseCase) {
        this.exportUseCase = exportUseCase;
    }

    @GetMapping("/{type}")
    public ResponseEntity<?> export(@PathVariable String type,
                                     @RequestParam(required = false) String format,
                                     @RequestParam(required = false) LocalDate dateFrom,
                                     @RequestParam(required = false) LocalDate dateTo,
                                     @RequestParam(defaultValue = "false") boolean audit) {
        String fmt = format != null ? format.toLowerCase() : "csv";

        if ("json".equals(fmt)) {
            List<Map<String, Object>> data = exportUseCase.exportJson(type, dateFrom, dateTo, audit);
            return ResponseEntity.ok(data);
        }

        ByteArrayInputStream data = exportUseCase.exportCsvPublic(type, fmt, dateFrom, dateTo, audit);
        String prefix = audit ? "AUDIT_" : "";
        String filename = prefix + type + "_" + LocalDate.now() + "." + fmt;
        String contentType = "csv".equals(fmt) ? "text/csv" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(new InputStreamResource(data));
    }
}

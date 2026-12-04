package com.aircargo.warehouseservice.infrastructure.document;

import com.aircargo.warehouseservice.application.port.ReceiptDocumentPort;
import com.aircargo.warehouseservice.domain.repository.WarehouseReceiptRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;

import java.util.UUID;

/** Implementa la generación de artefactos del recibo delegando en los renderers de infraestructura. */
public class ReceiptDocumentAdapter implements ReceiptDocumentPort {

    private static final Logger log = LoggerFactory.getLogger(ReceiptDocumentAdapter.class);

    private final WarehouseReceiptRepository receiptRepository;
    private final ReceiptExportService receiptExportService;
    private final ReceiptFullPdfService receiptFullPdfService;
    private final ReceiptEvidenceRenderer evidenceRenderer;

    public ReceiptDocumentAdapter(WarehouseReceiptRepository receiptRepository,
                                  ReceiptExportService receiptExportService,
                                  ReceiptFullPdfService receiptFullPdfService,
                                  ReceiptEvidenceRenderer evidenceRenderer) {
        this.receiptRepository = receiptRepository;
        this.receiptExportService = receiptExportService;
        this.receiptFullPdfService = receiptFullPdfService;
        this.evidenceRenderer = evidenceRenderer;
    }

    @Override
    public byte[] exportExcel(UUID receiptId) {
        return receiptExportService.generateAndPersistExcel(receiptId);
    }

    @Override
    public byte[] receiptPdf(UUID receiptId) {
        return receiptFullPdfService.generateReceiptPdf(receiptId);
    }

    @Override
    public String evidenceHtml(UUID receiptId) {
        return evidenceRenderer.evidenceHtml(receiptId);
    }

    @Override
    public byte[] evidencePdf(UUID receiptId) {
        return evidenceRenderer.evidencePdf(receiptId);
    }

    @Override
    @Async
    public void generateAsync(UUID receiptId) {
        try {
            receiptRepository.findById(receiptId).ifPresent(receipt -> {
                receiptExportService.generateAndPersistExcel(receiptId);
                receiptFullPdfService.generateReceiptPdf(receiptId);
            });
        } catch (Exception e) {
            log.error("Failed to generate persisted artifacts for receipt {}", receiptId, e);
        }
    }
}

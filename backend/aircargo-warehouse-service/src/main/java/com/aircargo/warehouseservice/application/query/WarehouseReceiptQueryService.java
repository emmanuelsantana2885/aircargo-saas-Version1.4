package com.aircargo.warehouseservice.application.query;

import com.aircargo.warehouseservice.application.dto.ReceiptPieceDTO;
import com.aircargo.warehouseservice.application.dto.WarehouseReceiptDTO;
import com.aircargo.warehouseservice.application.port.ReceiptDocumentPort;
import com.aircargo.warehouseservice.domain.repository.ReceiptPieceRepository;
import com.aircargo.warehouseservice.domain.repository.WarehouseReceiptRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Lado QUERY del recibo de bodega (paso 2 CQRS): solo lecturas, cacheadas y
 * sin estado ni efectos. Nunca muta ni publica eventos.
 */
public class WarehouseReceiptQueryService {

    private final WarehouseReceiptRepository receiptRepository;
    private final ReceiptPieceRepository pieceRepository;
    private final ReceiptDocumentPort documentPort;

    public WarehouseReceiptQueryService(WarehouseReceiptRepository receiptRepository,
                                       ReceiptPieceRepository pieceRepository,
                                       ReceiptDocumentPort documentPort) {
        this.receiptRepository = receiptRepository;
        this.pieceRepository = pieceRepository;
        this.documentPort = documentPort;
    }

    @Transactional(readOnly = true)
    @Cacheable("receipt-pieces")
    public List<ReceiptPieceDTO> getPieces(UUID receiptId) {
        return pieceRepository.findByReceiptId(receiptId).stream()
                .map(ReceiptPieceDTO::fromDomain)
                .toList();
    }

    @Transactional(readOnly = true)
    public String getSupportingDocsJson(UUID receiptId) {
        return receiptRepository.findById(receiptId)
                .map(r -> r.getSupportingDocs())
                .orElse("[]");
    }

    @Transactional(readOnly = true)
    public String getSupportingDocsHtml(UUID receiptId) {
        return documentPort.evidenceHtml(receiptId);
    }

    @Transactional(readOnly = true)
    public byte[] getSupportingDocsPdf(UUID receiptId) {
        return documentPort.evidencePdf(receiptId);
    }

    @Transactional(readOnly = true)
    public byte[] exportReceipt(UUID receiptId) {
        return documentPort.exportExcel(receiptId);
    }

    @Transactional(readOnly = true)
    public String getExportUrl(UUID receiptId) {
        return "/api/warehouse/receipts/" + receiptId + "/export";
    }

    @Transactional(readOnly = true)
    public byte[] getReceiptPdf(UUID receiptId) {
        return documentPort.receiptPdf(receiptId);
    }
}
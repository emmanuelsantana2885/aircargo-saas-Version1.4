package com.aircargo.warehouseservice.application.port;

import java.util.UUID;

/** Generación de los artefactos documentales de un recibo (Excel, PDF y evidencias). */
public interface ReceiptDocumentPort {

    /** Excel del recibo, generado y persistido. */
    byte[] exportExcel(UUID receiptId);

    /** PDF completo del recibo. */
    byte[] receiptPdf(UUID receiptId);

    /** Evidencias documentales en HTML. */
    String evidenceHtml(UUID receiptId);

    /** Evidencias documentales en PDF. */
    byte[] evidencePdf(UUID receiptId);

    /** Regenera Excel + PDF en segundo plano (best-effort). */
    void generateAsync(UUID receiptId);
}

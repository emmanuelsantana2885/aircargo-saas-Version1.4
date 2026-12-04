package com.aircargo.uldservice.application.port;

import com.aircargo.common.dto.LabelPrintRequest;

/** Renderizado de etiquetas de pallet (PDF/ZPL) a partir de una plantilla. */
public interface PalletLabelPort {

    byte[] renderPdf(LabelPrintRequest request);

    String renderZpl(LabelPrintRequest request);
}

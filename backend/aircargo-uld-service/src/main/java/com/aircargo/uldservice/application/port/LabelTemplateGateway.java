package com.aircargo.uldservice.application.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Acceso a las plantillas de etiqueta gestionadas por el servicio de MAWB. */
public interface LabelTemplateGateway {

    Optional<LabelTemplateRef> findById(UUID templateId);

    List<LabelTemplateRef> findByType(String type);

    record LabelTemplateRef(BigDecimal widthInches, BigDecimal heightInches, String orientation,
                            Integer dpi, String configJson, Boolean isDefault) {
    }
}

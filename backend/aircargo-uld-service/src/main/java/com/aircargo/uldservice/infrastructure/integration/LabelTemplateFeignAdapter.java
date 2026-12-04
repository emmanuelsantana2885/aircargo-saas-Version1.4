package com.aircargo.uldservice.infrastructure.integration;

import com.aircargo.feign.client.MawbClient;
import com.aircargo.feign.dto.LabelTemplateDTO;
import com.aircargo.uldservice.application.port.LabelTemplateGateway;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Traduce el contrato Feign de plantillas de etiqueta al puerto de aplicación. */
@Component
public class LabelTemplateFeignAdapter implements LabelTemplateGateway {

    private final MawbClient mawbClient;

    public LabelTemplateFeignAdapter(MawbClient mawbClient) {
        this.mawbClient = mawbClient;
    }

    @Override
    public Optional<LabelTemplateRef> findById(UUID templateId) {
        return Optional.ofNullable(mawbClient.getLabelTemplateById(templateId)).map(LabelTemplateFeignAdapter::toRef);
    }

    @Override
    public List<LabelTemplateRef> findByType(String type) {
        List<LabelTemplateDTO> templates = mawbClient.getLabelTemplates(type);
        return templates == null ? List.of() : templates.stream().map(LabelTemplateFeignAdapter::toRef).toList();
    }

    private static LabelTemplateRef toRef(LabelTemplateDTO dto) {
        return new LabelTemplateRef(dto.getWidthInches(), dto.getHeightInches(), dto.getOrientation(),
                dto.getDpi(), dto.getConfigJson(), dto.getIsDefault());
    }
}

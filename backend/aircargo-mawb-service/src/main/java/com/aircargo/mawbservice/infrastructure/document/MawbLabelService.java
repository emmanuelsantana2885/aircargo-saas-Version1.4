package com.aircargo.mawbservice.infrastructure.document;

import com.aircargo.common.dto.LabelPrintRequest;
import com.aircargo.common.label.LabelRenderer;
import com.aircargo.mawbservice.application.usecase.LabelTemplateUseCase;
import com.aircargo.mawbservice.domain.model.LabelTemplate;
import com.aircargo.mawbservice.domain.model.LabelType;
import com.aircargo.mawbservice.domain.model.Mawb;
import com.aircargo.mawbservice.domain.repository.MawbRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MawbLabelService {

    private final MawbRepository mawbRepository;
    private final LabelTemplateUseCase templateService;
    private final LabelRenderer renderer;

    public MawbLabelService(MawbRepository mawbRepository,
                            LabelTemplateUseCase templateService,
                            LabelRenderer renderer) {
        this.mawbRepository = mawbRepository;
        this.templateService = templateService;
        this.renderer = renderer;
    }

    private LabelRenderer.LabelSpec toSpec(LabelTemplate template) {
        LabelRenderer.LabelSpec spec = new LabelRenderer.LabelSpec();
        spec.widthInches = template.getWidthInches().doubleValue();
        spec.heightInches = template.getHeightInches().doubleValue();
        spec.orientation = template.getOrientation() != null ? template.getOrientation() : "HORIZONTAL";
        spec.dpi = template.getDpi() != null ? template.getDpi() : 203;
        spec.configJson = template.getConfigJson();
        return spec;
    }

    public LabelTemplate resolveTemplate(UUID templateId) {
        if (templateId != null) {
            return templateService.getEntityById(templateId)
                    .filter(t -> t.getType() == LabelType.CARGO)
                    .orElseThrow(() -> new IllegalArgumentException("Plantilla CARGO no encontrada: " + templateId));
        }
        return templateService.getDefault(LabelType.CARGO)
                .flatMap(dto -> templateService.getEntityById(dto.getId()))
                .orElseThrow(() -> new IllegalArgumentException("No hay plantilla de etiqueta CARGO configurada"));
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public byte[] renderPdf(LabelPrintRequest request) {
        LabelTemplate template = resolveTemplate(request.getTemplateId());
        List<Map<String, String>> dataList = buildDataList(request);
        if (dataList.isEmpty()) {
            throw new IllegalArgumentException("No se encontraron MAWBs para imprimir");
        }
        try {
            return renderer.renderPdf(toSpec(template), dataList, quantityOf(request));
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error generando PDF de etiquetas: " + e.getMessage(), e);
        }
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public String renderZpl(LabelPrintRequest request) {
        LabelTemplate template = resolveTemplate(request.getTemplateId());
        List<Map<String, String>> dataList = buildDataList(request);
        if (dataList.isEmpty()) {
            throw new IllegalArgumentException("No se encontraron MAWBs para imprimir");
        }
        return renderer.renderZpl(toSpec(template), dataList, quantityOf(request));
    }

    private int quantityOf(LabelPrintRequest request) {
        Integer q = request.getQuantity();
        return q == null ? 1 : Math.max(1, q);
    }

    private List<Map<String, String>> buildDataList(LabelPrintRequest request) {
        Map<UUID, Mawb> resolved = new LinkedHashMap<>();
        if (request.getIds() != null) {
            for (UUID id : request.getIds()) {
                if (id == null) continue;
                mawbRepository.findById(id).ifPresent(m -> resolved.put(m.getId(), m));
            }
        }
        if (request.getAwbNumbers() != null) {
            for (String awb : request.getAwbNumbers()) {
                if (awb == null || awb.isBlank()) continue;
                String trimmed = awb.trim();
                mawbRepository.findByAwbNumber(trimmed)
                        .or(() -> mawbRepository.findByAwbNumber(toIataForm(trimmed)))
                        .ifPresent(m -> resolved.put(m.getId(), m));
            }
        }
        List<Map<String, String>> dataList = new ArrayList<>();
        for (Mawb mawb : resolved.values()) {
            dataList.add(toData(mawb, request.getOverrides()));
        }
        return dataList;
    }

    private Map<String, String> toData(Mawb mawb, Map<String, Map<String, String>> overrides) {
        Map<String, String> data = new HashMap<>();
        data.put("AWB_NUMBER", nvl(mawb.getAwbNumber()));
        data.put("SHIPPER_NAME", nvl(mawb.getShipperName()));
        data.put("CONSIGNEE_NAME", nvl(mawb.getConsigneeName()));
        data.put("ORIGIN", nvl(mawb.getOrigin()));
        data.put("DESTINATION", nvl(mawb.getDestination()));
        data.put("PIECES", mawb.getPieces() != null ? String.valueOf(mawb.getPieces()) : "");
        data.put("WEIGHT_KG", decimal(mawb.getReportedWeightKg()));
        data.put("CHARGEABLE_KG", decimal(mawb.getChargeableWeightKg()));
        data.put("COMMODITY", mawb.getCommodityType() != null ? mawb.getCommodityType().name() : "");
        data.put("STATUS", mawb.getStatus() != null ? mawb.getStatus().name() : "");
        if (overrides != null) {
            if (mawb.getId() != null) {
                Map<String, String> byId = overrides.get(mawb.getId().toString());
                if (byId != null) data.putAll(byId);
            }
            if (mawb.getAwbNumber() != null) {
                Map<String, String> byAwb = overrides.get(mawb.getAwbNumber());
                if (byAwb != null) data.putAll(byAwb);
            }
        }
        return data;
    }

    private static String decimal(java.math.BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private static String toIataForm(String raw) {
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() == 11) {
            return digits.substring(0, 3) + "-" + digits.substring(3);
        }
        return raw;
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}
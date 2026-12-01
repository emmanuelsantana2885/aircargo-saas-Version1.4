package com.aircargo.uldservice.service;

import com.aircargo.common.dto.LabelPrintRequest;
import com.aircargo.common.label.LabelRenderer;
import com.aircargo.feign.client.FlightClient;
import com.aircargo.feign.client.MawbClient;
import com.aircargo.feign.dto.AirlineDTO;
import com.aircargo.feign.dto.FlightDTO;
import com.aircargo.feign.dto.LabelTemplateDTO;
import com.aircargo.uldservice.entity.Uld;
import com.aircargo.uldservice.entity.UldAwb;
import com.aircargo.uldservice.repository.UldAwbRepository;
import com.aircargo.uldservice.repository.UldRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class PalletLabelService {

    private final UldRepository uldRepository;
    private final UldAwbRepository uldAwbRepository;
    private final MawbClient mawbClient;
    private final FlightClient flightClient;
    private final LabelRenderer renderer;

    public PalletLabelService(UldRepository uldRepository,
                              UldAwbRepository uldAwbRepository,
                              MawbClient mawbClient,
                              FlightClient flightClient,
                              LabelRenderer renderer) {
        this.uldRepository = uldRepository;
        this.uldAwbRepository = uldAwbRepository;
        this.mawbClient = mawbClient;
        this.flightClient = flightClient;
        this.renderer = renderer;
    }

    public LabelRenderer.LabelSpec resolveSpec(UUID templateId) {
        LabelTemplateDTO dto;
        if (templateId != null) {
            dto = mawbClient.getLabelTemplateById(templateId);
            if (dto == null) throw new IllegalArgumentException("Plantilla PALLET no encontrada: " + templateId);
        } else {
            List<LabelTemplateDTO> templates = mawbClient.getLabelTemplates("PALLET");
            if (templates == null || templates.isEmpty()) {
                throw new IllegalArgumentException("No hay plantilla de etiqueta PALLET configurada");
            }
            dto = templates.stream()
                    .filter(t -> Boolean.TRUE.equals(t.getIsDefault()))
                    .findFirst()
                    .orElse(templates.get(0));
        }
        LabelRenderer.LabelSpec spec = new LabelRenderer.LabelSpec();
        spec.widthInches = dto.getWidthInches().doubleValue();
        spec.heightInches = dto.getHeightInches().doubleValue();
        spec.orientation = dto.getOrientation() != null ? dto.getOrientation() : "HORIZONTAL";
        spec.dpi = dto.getDpi() != null ? dto.getDpi() : 203;
        spec.configJson = dto.getConfigJson();
        return spec;
    }

    @Transactional(readOnly = true)
    public byte[] renderPdf(LabelPrintRequest request) {
        LabelRenderer.LabelSpec spec = resolveSpec(request.getTemplateId());
        List<Map<String, String>> dataList = buildDataList(request);
        if (dataList.isEmpty()) {
            throw new IllegalArgumentException("No se encontraron ULDs para imprimir");
        }
        try {
            return renderer.renderPdf(spec, dataList, quantityOf(request));
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error generando PDF de pallet labels: " + e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public String renderZpl(LabelPrintRequest request) {
        LabelRenderer.LabelSpec spec = resolveSpec(request.getTemplateId());
        List<Map<String, String>> dataList = buildDataList(request);
        if (dataList.isEmpty()) {
            throw new IllegalArgumentException("No se encontraron ULDs para imprimir");
        }
        return renderer.renderZpl(spec, dataList, quantityOf(request));
    }

    private int quantityOf(LabelPrintRequest request) {
        Integer q = request.getQuantity();
        return q == null ? 1 : Math.max(1, q);
    }

    private List<Map<String, String>> buildDataList(LabelPrintRequest request) {
        List<Map<String, String>> dataList = new ArrayList<>();
        if (request.getIds() == null) return dataList;
        Set<UUID> seen = new LinkedHashSet<>();
        Map<UUID, FlightDTO> flightCache = new HashMap<>();
        Map<UUID, AirlineDTO> airlineCache = new HashMap<>();
        for (UUID id : request.getIds()) {
            if (id == null || !seen.add(id)) continue;
            Uld uld = uldRepository.findById(id).orElse(null);
            if (uld == null) continue;
            dataList.add(toData(uld, request.getOverrides(), flightCache, airlineCache));
        }
        return dataList;
    }

    private Map<String, String> toData(Uld uld,
                                       Map<String, Map<String, String>> overrides,
                                       Map<UUID, FlightDTO> flightCache,
                                       Map<UUID, AirlineDTO> airlineCache) {
        Map<String, String> data = new HashMap<>();
        data.put("ULD_NUMBER", nvl(uld.getUldNumber()));
        data.put("ULD_TYPE", nvl(uld.getUldType()));
        data.put("POSITION", nvl(uld.getPosition()));
        data.put("CONFIG", nvl(uld.getConfig()));
        data.put("SEAL", nvl(uld.getSealNumber()));
        data.put("STATUS", uld.getStatus() != null ? uld.getStatus().name() : "");
        data.put("DESTINATION", nvl(uld.getDestination()));
        data.put("LOADED_BY", nvl(uld.getLoadedBy()));
        data.put("WEIGHED_BY", nvl(uld.getWeighedBy()));
        data.put("CONFIRMED_WITH", nvl(uld.getConfirmedWith()));
        data.put("GROSS_LBS", decimal(uld.getGrossWeightLbs()));
        data.put("TARE_LBS", decimal(uld.getTareLbs()));
        data.put("NET_LBS", decimal(uld.getNetWeightLbs()));
        data.put("GROSS_KG", decimal(uld.getGrossWeightKg()));
        data.put("TARE_KG", decimal(uld.getTareKg()));
        data.put("NET_KG", decimal(uld.getNetWeightKg()));

        FlightDTO flight = resolveFlight(uld, flightCache);
        appendAirline(data, uld, flight, airlineCache);
        data.put("FLIGHT_NUMBER", flight != null && flight.getFlightNumber() != null ? flight.getFlightNumber() : "");
        data.put("FLIGHT_DATE", flight != null && flight.getFlightDate() != null ? flight.getFlightDate().toString() : "");
        data.put("FLIGHT_ROUTE", (flight != null && flight.getOrigin() != null ? flight.getOrigin() : "")
                + "-" + (flight != null && flight.getDestination() != null ? flight.getDestination() : ""));

        List<UldAwb> awbs = uldAwbRepository.findByUldId(uld.getId());
        int totalPieces = awbs.stream().mapToInt(a -> a.getPieces() != null ? a.getPieces() : 0).sum();
        data.put("PIECES", String.valueOf(totalPieces));
        data.put("MAWBS_COUNT", String.valueOf(awbs.size()));

        if (overrides != null) {
            if (uld.getId() != null) {
                Map<String, String> byId = overrides.get(uld.getId().toString());
                if (byId != null) data.putAll(byId);
            }
            if (uld.getUldNumber() != null) {
                Map<String, String> byNumber = overrides.get(uld.getUldNumber());
                if (byNumber != null) data.putAll(byNumber);
            }
        }
        return data;
    }

    private FlightDTO resolveFlight(Uld uld, Map<UUID, FlightDTO> cache) {
        if (uld.getFlightId() == null) return null;
        if (cache.containsKey(uld.getFlightId())) return cache.get(uld.getFlightId());
        FlightDTO flight = null;
        try {
            flight = flightClient.getFlightById(uld.getFlightId());
        } catch (Exception ignored) {
        }
        cache.put(uld.getFlightId(), flight);
        return flight;
    }

    private void appendAirline(Map<String, String> data, Uld uld, FlightDTO flight, Map<UUID, AirlineDTO> cache) {
        UUID airlineId = flight != null ? flight.getAirlineId() : null;
        if (airlineId == null) airlineId = uld.getAirlineId();
        AirlineDTO airline = null;
        if (airlineId != null) {
            if (cache.containsKey(airlineId)) {
                airline = cache.get(airlineId);
            } else {
                try {
                    airline = flightClient.getAirlineById(airlineId);
                } catch (Exception ignored) {
                }
                cache.put(airlineId, airline);
            }
        }
        data.put("AIRLINE", airline != null && airline.getName() != null ? airline.getName() : "");
        data.put("AIRLINE_CODE", airline != null && airline.getCode() != null ? airline.getCode() : "");
    }

    private static String decimal(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}

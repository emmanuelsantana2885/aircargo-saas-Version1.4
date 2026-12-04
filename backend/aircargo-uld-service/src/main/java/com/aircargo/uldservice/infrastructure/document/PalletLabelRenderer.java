package com.aircargo.uldservice.infrastructure.document;

import com.aircargo.common.dto.LabelPrintRequest;
import com.aircargo.common.label.LabelRenderer;
import com.aircargo.uldservice.application.port.FlightDirectory;
import com.aircargo.uldservice.application.port.LabelTemplateGateway;
import com.aircargo.uldservice.application.port.PalletLabelPort;
import com.aircargo.uldservice.domain.model.Uld;
import com.aircargo.uldservice.domain.model.UldAwb;
import com.aircargo.uldservice.domain.repository.UldAwbRepository;
import com.aircargo.uldservice.domain.repository.UldRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Genera las etiquetas de pallet (PDF/ZPL) a partir de la plantilla PALLET configurada. */
@Component
public class PalletLabelRenderer implements PalletLabelPort {

    private final UldRepository uldRepository;
    private final UldAwbRepository uldAwbRepository;
    private final LabelTemplateGateway labelTemplateGateway;
    private final FlightDirectory flightDirectory;
    private final LabelRenderer renderer;

    public PalletLabelRenderer(UldRepository uldRepository,
                               UldAwbRepository uldAwbRepository,
                               LabelTemplateGateway labelTemplateGateway,
                               FlightDirectory flightDirectory,
                               LabelRenderer renderer) {
        this.uldRepository = uldRepository;
        this.uldAwbRepository = uldAwbRepository;
        this.labelTemplateGateway = labelTemplateGateway;
        this.flightDirectory = flightDirectory;
        this.renderer = renderer;
    }

    public LabelRenderer.LabelSpec resolveSpec(UUID templateId) {
        LabelTemplateGateway.LabelTemplateRef dto;
        if (templateId != null) {
            dto = labelTemplateGateway.findById(templateId)
                    .orElseThrow(() -> new IllegalArgumentException("Plantilla PALLET no encontrada: " + templateId));
        } else {
            List<LabelTemplateGateway.LabelTemplateRef> templates = labelTemplateGateway.findByType("PALLET");
            if (templates.isEmpty()) {
                throw new IllegalArgumentException("No hay plantilla de etiqueta PALLET configurada");
            }
            dto = templates.stream()
                    .filter(t -> Boolean.TRUE.equals(t.isDefault()))
                    .findFirst()
                    .orElse(templates.get(0));
        }
        LabelRenderer.LabelSpec spec = new LabelRenderer.LabelSpec();
        spec.widthInches = dto.widthInches().doubleValue();
        spec.heightInches = dto.heightInches().doubleValue();
        spec.orientation = dto.orientation() != null ? dto.orientation() : "HORIZONTAL";
        spec.dpi = dto.dpi() != null ? dto.dpi() : 203;
        spec.configJson = dto.configJson();
        return spec;
    }

    @Override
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

    @Override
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
        Map<UUID, FlightDirectory.FlightRef> flightCache = new HashMap<>();
        Map<UUID, FlightDirectory.AirlineRef> airlineCache = new HashMap<>();
        for (UUID id : request.getIds()) {
            if (id == null || !seen.add(id)) continue;
            Optional<Uld> uld = uldRepository.findById(id);
            if (uld.isEmpty()) continue;
            dataList.add(toData(uld.get(), request.getOverrides(), flightCache, airlineCache));
        }
        return dataList;
    }

    private Map<String, String> toData(Uld uld,
                                       Map<String, Map<String, String>> overrides,
                                       Map<UUID, FlightDirectory.FlightRef> flightCache,
                                       Map<UUID, FlightDirectory.AirlineRef> airlineCache) {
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

        FlightDirectory.FlightRef flight = resolveFlight(uld, flightCache);
        appendAirline(data, uld, flight, airlineCache);
        data.put("FLIGHT_NUMBER", flight != null && flight.flightNumber() != null ? flight.flightNumber() : "");
        data.put("FLIGHT_DATE", flight != null && flight.flightDate() != null ? flight.flightDate().toString() : "");
        data.put("FLIGHT_ROUTE", (flight != null && flight.origin() != null ? flight.origin() : "")
                + "-" + (flight != null && flight.destination() != null ? flight.destination() : ""));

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

    private FlightDirectory.FlightRef resolveFlight(Uld uld, Map<UUID, FlightDirectory.FlightRef> cache) {
        if (uld.getFlightId() == null) return null;
        if (cache.containsKey(uld.getFlightId())) return cache.get(uld.getFlightId());
        FlightDirectory.FlightRef flight = flightDirectory.findFlight(uld.getFlightId()).orElse(null);
        cache.put(uld.getFlightId(), flight);
        return flight;
    }

    private void appendAirline(Map<String, String> data, Uld uld, FlightDirectory.FlightRef flight,
                               Map<UUID, FlightDirectory.AirlineRef> cache) {
        UUID airlineId = flight != null ? flight.airlineId() : null;
        if (airlineId == null) airlineId = uld.getAirlineId();
        FlightDirectory.AirlineRef airline = null;
        if (airlineId != null) {
            if (cache.containsKey(airlineId)) {
                airline = cache.get(airlineId);
            } else {
                airline = flightDirectory.findAirline(airlineId).orElse(null);
                cache.put(airlineId, airline);
            }
        }
        data.put("AIRLINE", airline != null && airline.name() != null ? airline.name() : "");
        data.put("AIRLINE_CODE", airline != null && airline.code() != null ? airline.code() : "");
    }

    private static String decimal(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}

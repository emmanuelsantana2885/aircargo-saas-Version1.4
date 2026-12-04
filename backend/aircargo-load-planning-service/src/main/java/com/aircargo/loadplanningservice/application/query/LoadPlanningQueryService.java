package com.aircargo.loadplanningservice.application.query;

import com.aircargo.common.entity.CommodityType;
import com.aircargo.feign.dto.FlightDTO;
import com.aircargo.feign.dto.MawbDTO;
import com.aircargo.feign.dto.UldAwbDTO;
import com.aircargo.feign.dto.UldDTO;
import com.aircargo.loadplanningservice.application.dto.LoadPlanningDTO;
import com.aircargo.loadplanningservice.application.dto.LoadPlanningUldDTO;
import com.aircargo.loadplanningservice.application.port.FlightGateway;
import com.aircargo.loadplanningservice.application.port.MawbGateway;
import com.aircargo.loadplanningservice.application.port.UldGateway;
import com.aircargo.loadplanningservice.infrastructure.service.WeightBalanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class LoadPlanningQueryService {

    private static final Logger log = LoggerFactory.getLogger(LoadPlanningQueryService.class);

    private final FlightGateway flightGateway;
    private final UldGateway uldGateway;
    private final MawbGateway mawbGateway;
    private final WeightBalanceService weightBalanceService;

    public LoadPlanningQueryService(FlightGateway flightGateway,
                                   UldGateway uldGateway,
                                   MawbGateway mawbGateway,
                                   WeightBalanceService weightBalanceService) {
        this.flightGateway = flightGateway;
        this.uldGateway = uldGateway;
        this.mawbGateway = mawbGateway;
        this.weightBalanceService = weightBalanceService;
    }

    private UldAwbDTO enrichFromMawb(UldAwbDTO link) {
        try {
            MawbDTO mawb = null;
            if (link.getMawbId() != null) {
                mawb = mawbGateway.getMawbById(link.getMawbId());
            }
            if (mawb == null && link.getMawbLabel() != null) {
                String canonical = normalizeAwb(link.getMawbLabel());
                if (canonical != null) {
                    mawb = mawbGateway.getMawbByAwbNumber(canonical);
                }
            }
            if (mawb == null) return link;
            if (mawb.getCommodityType() != null) link.setDescription(mapCommodityType(mawb.getCommodityType()));
            if (mawb.getStatus() != null) link.setStatus(mawb.getStatus());
            if (mawb.getDestination() != null) link.setDestination(mawb.getDestination());
        } catch (Exception e) {
            log.warn("enrichFromMawb fallback (link {}) {}", link.getMawbLabel(), e.getMessage());
        }
        return link;
    }

    private String normalizeAwb(String raw) {
        if (raw == null) return null;
        String digits = raw.replaceAll("[\\s\\-/_]", "");
        if (digits.length() != 11) return null;
        return digits.substring(0, 3) + "-" + digits.substring(3);
    }

    private CommodityType mapCommodityType(String description) {
        if (description == null || description.isBlank()) {
            return CommodityType.GENERAL;
        }
        String normalized = description.trim().toUpperCase(Locale.ROOT).replace(" ", "_").replace("-", "_");
        try {
            return CommodityType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return CommodityType.GENERAL;
        }
    }

    @Cacheable(value = "load-plans", key = "#flightId")
    public Optional<LoadPlanningDTO> getByFlightId(UUID flightId) {
        try {
            FlightDTO flight = flightGateway.getFlightById(flightId);
            if (flight == null) return Optional.empty();

            List<UldDTO> ulds = uldGateway.getUlds(null, flightId);

            List<LoadPlanningUldDTO> uldDtos = ulds.stream()
                    .map(uld -> {
                        List<UldAwbDTO> awbs = uld.getAwbs();
                        if (awbs == null) {
                            awbs = uldGateway.getUldAwbs(uld.getId(), null);
                        }
                        if (awbs != null) {
                            awbs = awbs.stream().map(this::enrichFromMawb).collect(Collectors.toList());
                        }

                        LoadPlanningUldDTO dto = new LoadPlanningUldDTO();
                        dto.setId(uld.getId());
                        dto.setUldNumber(uld.getUldNumber());
                        dto.setUldType(uld.getUldType());
                        dto.setPosition(uld.getPosition());
                        dto.setConfig(uld.getConfig());
                        dto.setSealNumber(uld.getSealNumber());
                        dto.setTareLbs(uld.getTareLbs());
                        dto.setGrossWeightLbs(uld.getGrossWeightLbs());
                        dto.setNetWeightLbs(uld.getNetWeightLbs());
                        dto.setStatus(uld.getStatus());
                        dto.setAwbs(awbs);
                        dto.setDestination(uld.getDestination());
                        dto.setLoadedBy(uld.getLoadedBy());
                        dto.setWeighedBy(uld.getWeighedBy());
                        dto.setConfirmedWith(uld.getConfirmedWith());
                        dto.setCompletedAt(uld.getCompletedAt() != null ? uld.getCompletedAt().toString() : null);
                        return dto;
                    })
                    .collect(Collectors.toList());

            String airlineName = null;
            String airlineCode = null;
            try {
                var airline = flightGateway.getAirlineById(flight.getAirlineId());
                if (airline != null) {
                    airlineName = airline.getName();
                    airlineCode = airline.getCode() != null ? airline.getCode()
                            : (airline.getIataCode() != null ? airline.getIataCode() : null);
                }
            } catch (Exception ignored) {}

            LoadPlanningDTO result = new LoadPlanningDTO();
            result.setFlightId(flight.getId());
            result.setFlightNumber(flight.getFlightNumber());
            result.setOrigin(flight.getOrigin());
            result.setDestination(flight.getDestination());
            result.setAircraftReg(flight.getAircraftReg());
            result.setAircraftType(flight.getAircraftType());
            result.setFlightDate(flight.getFlightDate());
            result.setTotalPositions(flight.getTotalPositions());
            result.setMaxPayloadKg(flight.getMaxPayloadKg() != null
                    ? java.math.BigDecimal.valueOf(flight.getMaxPayloadKg()) : null);
            result.setUlds(uldDtos);
            result.setAirlineName(airlineName);
            result.setAirlineCode(airlineCode);
            try {
                result.setWeightBalance(weightBalanceService.compute(flight.getAircraftType(), uldDtos));
            } catch (Exception e) {
                log.warn("Weight & balance computation failed for flight {}: {}", flightId, e.getMessage());
            }
            return Optional.of(result);
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
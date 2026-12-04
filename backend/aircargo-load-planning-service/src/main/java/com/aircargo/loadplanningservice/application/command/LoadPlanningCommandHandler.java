package com.aircargo.loadplanningservice.application.command;

import com.aircargo.common.entity.CommodityType;
import com.aircargo.feign.dto.FlightDTO;
import com.aircargo.feign.dto.MawbDTO;
import com.aircargo.feign.dto.UldAwbDTO;
import com.aircargo.feign.dto.UldDTO;
import com.aircargo.loadplanningservice.application.dto.LoadPlanningDTO;
import com.aircargo.loadplanningservice.application.port.FlightEventPublisher;
import com.aircargo.loadplanningservice.application.port.FlightGateway;
import com.aircargo.loadplanningservice.application.port.MawbGateway;
import com.aircargo.loadplanningservice.application.port.UldGateway;
import com.aircargo.loadplanningservice.application.query.LoadPlanningQueryService;
import com.aircargo.loadplanningservice.infrastructure.service.WeightBalanceService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class LoadPlanningCommandHandler {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(LoadPlanningCommandHandler.class);

    private static final Set<String> ALLOWED_RECOVERY_EXCEPTION_TYPES =
            Set.of("FLIGHT_PROBLEM", "OPERATIONAL_DEVIATION", "OTHER");

    private final FlightGateway flightGateway;
    private final UldGateway uldGateway;
    private final MawbGateway mawbGateway;
    private final FlightEventPublisher flightEventPublisher;
    private final WeightBalanceService weightBalanceService;
    private final LoadPlanningQueryService queryService;

    public LoadPlanningCommandHandler(FlightGateway flightGateway,
                                     UldGateway uldGateway,
                                     MawbGateway mawbGateway,
                                     FlightEventPublisher flightEventPublisher,
                                     WeightBalanceService weightBalanceService,
                                     LoadPlanningQueryService queryService) {
        this.flightGateway = flightGateway;
        this.uldGateway = uldGateway;
        this.mawbGateway = mawbGateway;
        this.flightEventPublisher = flightEventPublisher;
        this.weightBalanceService = weightBalanceService;
        this.queryService = queryService;
    }

    @CacheEvict(value = "load-plans", key = "#flightId")
    public LoadPlanningDTO closeLoadPlan(UUID flightId) {
        FlightDTO flight = flightGateway.getFlightById(flightId);
        if (flight == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Flight not found: " + flightId);
        }

        flightGateway.updateFlightStatus(flightId, "DEPARTED");
        publishFlightDeparted(flight);

        List<UldDTO> ulds = uldGateway.getUlds(null, flightId);

        Map<UUID, Integer> dispatchedPiecesByMawb = new HashMap<>();
        for (UldDTO uld : ulds) {
            List<UldAwbDTO> links = uld.getAwbs();
            if (links == null) {
                links = uldGateway.getUldAwbs(uld.getId(), null);
            }
            if (links != null) {
                for (UldAwbDTO link : links) {
                    if (link.getMawbId() != null) {
                        dispatchedPiecesByMawb.merge(link.getMawbId(),
                                link.getPieces() != null ? link.getPieces() : 0,
                                Integer::sum);
                    }
                }
            }
        }

        Set<UUID> processedMawbs = new HashSet<>();
        for (UldDTO uld : ulds) {
            List<UldAwbDTO> links = uld.getAwbs();
            if (links == null) {
                links = uldGateway.getUldAwbs(uld.getId(), null);
            }
            if (links == null) continue;
            for (UldAwbDTO link : links) {
                if (link.getMawbId() == null || !processedMawbs.add(link.getMawbId())) continue;
                try {
                    MawbDTO mawb = mawbGateway.getMawbById(link.getMawbId());
                    if (mawb == null || !flightId.equals(mawb.getFlightId())) continue;
                    String current = mawb.getStatus();
                    if ("DISPATCHED".equals(current) || "PARTIAL_DISPATCHED".equals(current)) continue;
                    Integer dispatched = dispatchedPiecesByMawb.getOrDefault(link.getMawbId(), 0);
                    Integer total = mawb.getPieces() != null ? mawb.getPieces() : 0;
                    String newStatus;
                    if (total > 0 && dispatched >= total) {
                        newStatus = "DISPATCHED";
                    } else if (dispatched > 0) {
                        newStatus = "PARTIAL_DISPATCHED";
                    } else {
                        newStatus = null;
                    }
                    if (newStatus != null) {
                        mawbGateway.updateMawbStatus(link.getMawbId(), newStatus);
                        log.info("Close load plan {}: MAWB {} -> {} (dispatched={}/total={})",
                                flightId, link.getMawbId(), newStatus, dispatched, total);
                    }
                } catch (Exception e) {
                    log.warn("Failed to set MAWB status for {} on flight {}: {}", link.getMawbId(), flightId, e.getMessage());
                }
            }
        }

        try {
            Map<String, Object> dispatched = uldGateway.dispatchFlight(flightId);
            log.info("Close load plan {}: dispatched ULDs -> {}", flightId, dispatched);
        } catch (Exception e) {
            log.warn("Failed to dispatch ULDs for flight {}: {}", flightId, e.getMessage());
        }

        return queryService.getByFlightId(flightId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Load plan not found after close"));
    }

    @CacheEvict(value = "load-plans", key = "#flightId")
    public LoadPlanningDTO holdLoadPlan(UUID flightId, String status, String reason) {
        FlightDTO flight = flightGateway.getFlightById(flightId);
        if (flight == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Flight not found: " + flightId);
        }

        String targetStatus = (status == null || status.isBlank()) ? "DELAYED" : status.trim().toUpperCase(Locale.ROOT);
        if (!"SCHEDULED".equals(targetStatus) && !"DELAYED".equals(targetStatus) && !"CANCELLED".equals(targetStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hold status must be SCHEDULED, DELAYED or CANCELLED");
        }

        String current = flight.getStatus();
        if (!"DEPARTED".equals(current)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only DEPARTED flights can be held (current status: " + current + ")");
        }

        log.info("Holding flight {} {} -> {} (reason: {})", flight.getFlightNumber(), flight.getId(),
                targetStatus, reason != null && !reason.isBlank() ? reason : "-");

        flightGateway.updateFlightStatus(flightId, targetStatus);

        int reverted = 0;
        try {
            List<MawbDTO> mawbs = mawbGateway.getMawbsByFlight(flightId);
            for (MawbDTO mawb : mawbs) {
                if (mawb.getId() == null) continue;
                if (!"DISPATCHED".equals(mawb.getStatus()) && !"PARTIAL_DISPATCHED".equals(mawb.getStatus())) continue;
                try {
                    mawbGateway.updateMawbStatus(mawb.getId(), "LOADED");
                    reverted++;
                } catch (Exception e) {
                    log.warn("Failed to revert MAWB {} to LOADED: {}", mawb.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("Could not revert MAWBs for flight {}: {}", flightId, e.getMessage());
        }
        log.info("Hold: reverted {} MAWB(s) to LOADED for flight {}", reverted, flightId);

        return queryService.getByFlightId(flightId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Load plan not found after hold"));
    }

    @CacheEvict(value = "load-plans", key = "#flightId")
    public LoadPlanningDTO recoverLoadPlan(UUID flightId, String exceptionType, String reason) {
        FlightDTO flight = flightGateway.getFlightById(flightId);
        if (flight == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Flight not found: " + flightId);
        }

        String type = (exceptionType == null || exceptionType.isBlank())
                ? null : exceptionType.trim().toUpperCase(Locale.ROOT);
        if (type == null || !ALLOWED_RECOVERY_EXCEPTION_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A valid exceptionType is required to recover a dispatched load plan "
                            + "(FLIGHT_PROBLEM, OPERATIONAL_DEVIATION, OTHER)");
        }
        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A reason is required to recover a dispatched load plan");
        }

        String current = flight.getStatus();
        if (!"DEPARTED".equals(current)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only DEPARTED flights can be recovered (current status: " + current + ")");
        }

        log.warn("Recovering dispatched load plan for flight {} {} - exception={} reason={}",
                flight.getFlightNumber(), flightId, type, reason.trim());

        flightGateway.updateFlightStatus(flightId, "SCHEDULED");

        int reverted = 0;
        try {
            List<MawbDTO> mawbs = mawbGateway.getMawbsByFlight(flightId);
            for (MawbDTO mawb : mawbs) {
                if (mawb.getId() == null) continue;
                if (!"DISPATCHED".equals(mawb.getStatus()) && !"PARTIAL_DISPATCHED".equals(mawb.getStatus())) continue;
                try {
                    mawbGateway.updateMawbStatus(mawb.getId(), "LOADED");
                    reverted++;
                } catch (Exception e) {
                    log.warn("Failed to revert MAWB {} to LOADED: {}", mawb.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("Could not revert MAWBs for flight {}: {}", flightId, e.getMessage());
        }

        int recoveredUlds = 0;
        try {
            Map<String, Object> recovered = uldGateway.recoverFlight(flightId);
            Object count = recovered != null ? recovered.get("recovered") : null;
            recoveredUlds = count instanceof Number n ? n.intValue() : 0;
        } catch (Exception e) {
            log.warn("Failed to recover ULDs for flight {}: {}", flightId, e.getMessage());
        }

        log.info("Recovered load plan for flight {}: {} MAWB(s) reverted, {} ULD(s) restored",
                flightId, reverted, recoveredUlds);

        return queryService.getByFlightId(flightId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Load plan not found after recovery"));
    }

    private void publishFlightDeparted(FlightDTO flight) {
        try {
            flightEventPublisher.flightDeparted(flight.getId(), flight.getFlightNumber(), flight.getAirlineId());
            log.info("Published flight.departed event for flight {}", flight.getId());
        } catch (Exception e) {
            log.warn("Failed to publish flight.departed for flight {}: {}", flight.getId(), e.getMessage());
        }
    }
}
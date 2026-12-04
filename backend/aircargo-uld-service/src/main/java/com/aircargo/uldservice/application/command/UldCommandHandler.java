package com.aircargo.uldservice.application.command;

import com.aircargo.uldservice.application.dto.UldAwbDTO;
import com.aircargo.uldservice.application.dto.UldDTO;
import com.aircargo.uldservice.application.port.MawbGateway;
import com.aircargo.uldservice.application.port.UldEventPublisher;
import com.aircargo.uldservice.domain.model.Uld;
import com.aircargo.uldservice.domain.model.UldAwb;
import com.aircargo.uldservice.domain.model.UldFlightOperator;
import com.aircargo.uldservice.domain.model.UldStatus;
import com.aircargo.uldservice.domain.model.UldTypes;
import com.aircargo.uldservice.domain.repository.UldAwbRepository;
import com.aircargo.uldservice.domain.repository.UldFlightOperatorRepository;
import com.aircargo.uldservice.domain.repository.UldRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class UldCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(UldCommandHandler.class);
    private static final BigDecimal KG_PER_LB = new BigDecimal("0.453592");

    private final UldRepository uldRepository;
    private final UldAwbRepository uldAwbRepository;
    private final UldFlightOperatorRepository uldFlightOperatorRepository;
    private final MawbGateway mawbGateway;
    private final UldEventPublisher eventPublisher;

    public UldCommandHandler(UldRepository uldRepository, UldAwbRepository uldAwbRepository,
                            UldFlightOperatorRepository uldFlightOperatorRepository,
                            MawbGateway mawbGateway, UldEventPublisher eventPublisher) {
        this.uldRepository = uldRepository;
        this.uldAwbRepository = uldAwbRepository;
        this.uldFlightOperatorRepository = uldFlightOperatorRepository;
        this.mawbGateway = mawbGateway;
        this.eventPublisher = eventPublisher;
    }

    private void publishUldUpdated(Uld uld) {
        eventPublisher.uldUpdated(uld.getId(), uld.getUldNumber(), uld.getFlightId());
    }

    private void computeMetricWeights(Uld e) {
        if (e.getTareLbs() != null) {
            e.setTareKg(e.getTareLbs().multiply(KG_PER_LB).setScale(2, RoundingMode.HALF_UP));
        }
        if (e.getGrossWeightLbs() != null) {
            e.setGrossWeightKg(e.getGrossWeightLbs().multiply(KG_PER_LB).setScale(2, RoundingMode.HALF_UP));
        }
        if (e.getGrossWeightLbs() != null && e.getTareLbs() != null) {
            BigDecimal netLbs = e.getGrossWeightLbs().subtract(e.getTareLbs());
            e.setNetWeightLbs(netLbs);
            e.setNetWeightKg(netLbs.multiply(KG_PER_LB).setScale(2, RoundingMode.HALF_UP));
        }
    }

    private UldDTO enrichWithAwbs(UldDTO dto) {
        if (dto == null || dto.getId() == null) return dto;
        List<UldAwbDTO> awbs = uldAwbRepository.findByUldId(dto.getId())
                .stream().map(UldAwbDTO::fromEntity).collect(Collectors.toList());
        dto.setAwbs(awbs);
        return dto;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private void validateOperatorsPresent(Uld uld) {
        if (uld.getFlightId() == null) return;
        if (isBlank(uld.getLoadedBy()) || isBlank(uld.getWeighedBy()) || isBlank(uld.getConfirmedWith())) {
            throw new IllegalArgumentException(
                    "Un ULD asignado a un vuelo requiere Loaded By, Weighed By y Confirmed With");
        }
    }

    private void upsertFlightOperator(Uld uld) {
        if (uld.getFlightId() == null || uld.getId() == null) return;
        UldFlightOperator op = uldFlightOperatorRepository
                .findByUldIdAndFlightId(uld.getId(), uld.getFlightId())
                .orElseGet(() -> {
                    UldFlightOperator created = new UldFlightOperator();
                    created.setUldId(uld.getId());
                    created.setFlightId(uld.getFlightId());
                    return created;
                });
        op.setLoadedBy(uld.getLoadedBy());
        op.setWeighedBy(uld.getWeighedBy());
        op.setConfirmedWith(uld.getConfirmedWith());
        uldFlightOperatorRepository.save(op);
    }

    private void ensureFlightOperatorCopy(Uld uld) {
        if (uld.getFlightId() == null || uld.getId() == null) return;
        if (uldFlightOperatorRepository.findByUldIdAndFlightId(uld.getId(), uld.getFlightId()).isPresent()) return;
        UldFlightOperator op = new UldFlightOperator();
        op.setUldId(uld.getId());
        op.setFlightId(uld.getFlightId());
        op.setLoadedBy(uld.getLoadedBy());
        op.setWeighedBy(uld.getWeighedBy());
        op.setConfirmedWith(uld.getConfirmedWith());
        uldFlightOperatorRepository.save(op);
    }

    private void validateUldType(String uldType) {
        if (!UldTypes.isValid(uldType)) {
            throw new IllegalArgumentException("uldType inválido: use 3-5 caracteres alfanuméricos (ej. PMC, AKE). Regístrelo primero en el catálogo de tipos ULD");
        }
    }

    private boolean isCompletedStatus(UldStatus status) {
        if (status == null) return false;
        return switch (status) {
            case BUILT, SEALED, LOADED, OFFLOADED, LEFT_BEHIND -> true;
            default -> false;
        };
    }

    private void setMawbStatusToLoaded(UUID uldId) {
        try {
            List<UldAwb> links = uldAwbRepository.findByUldId(uldId);
            for (UldAwb link : links) {
                if (link.getMawbId() == null) continue;
                try {
                    Optional<MawbGateway.MawbRef> mawb = mawbGateway.findById(link.getMawbId());
                    if (mawb.isPresent()
                            && ("BOOKED".equals(mawb.get().status()) || "RECEIVED".equals(mawb.get().status()))) {
                        mawbGateway.updateStatus(link.getMawbId(), "LOADED");
                        log.info("Auto-set MAWB {} status to LOADED (ULD assigned to flight)", link.getMawbId());
                    }
                } catch (Exception e) {
                    log.warn("Failed to set MAWB {} to LOADED: {}", link.getMawbId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to resolve ULD-AWB links for ULD {}: {}", uldId, e.getMessage());
        }
    }

    @Transactional
    @CacheEvict(value = {"ulds", "uld-awbs"}, allEntries = true)
    public UldDTO create(UldDTO dto) {
        if (dto.getUldType() != null) validateUldType(dto.getUldType());
        Uld e = UldDTO.toEntity(dto);
        if (e.getStatus() == null) e.setStatus(UldStatus.OPEN);
        if (!dto.isSkipOperatorValidation()) validateOperatorsPresent(e);
        computeMetricWeights(e);
        Uld saved = uldRepository.save(e);
        if (!dto.isSkipOperatorValidation()) upsertFlightOperator(saved);
        publishUldUpdated(saved);
        return enrichWithAwbs(UldDTO.fromEntity(saved));
    }

    @Transactional
    @CacheEvict(value = {"ulds", "uld-awbs"}, allEntries = true)
    public Optional<UldDTO> update(UUID id, UldDTO dto) {
        return update(id, dto, true);
    }

    @Transactional
    @CacheEvict(value = {"ulds", "uld-awbs"}, allEntries = true)
    public Optional<UldDTO> update(UUID id, UldDTO dto, boolean enforceOperatorMandatory) {
        return uldRepository.findById(id)
                .map(existing -> {
                    if (dto.getAirlineId() != null) existing.setAirlineId(dto.getAirlineId());
                    if (dto.getFlightId() != null) existing.setFlightId(dto.getFlightId());
                    if (dto.getUldNumber() != null) existing.setUldNumber(dto.getUldNumber());
                    if (dto.getUldType() != null) {
                        validateUldType(dto.getUldType());
                        existing.setUldType(dto.getUldType());
                    }
                    if (dto.getPosition() != null) existing.setPosition(dto.getPosition());
                    if (dto.getConfig() != null) existing.setConfig(dto.getConfig());
                    if (dto.getSealNumber() != null) existing.setSealNumber(dto.getSealNumber());
                    if (dto.getTareLbs() != null) {
                        existing.setTareLbs(dto.getTareLbs());
                        existing.setTareKg(dto.getTareLbs().multiply(KG_PER_LB));
                    }
                    if (dto.getGrossWeightLbs() != null) {
                        existing.setGrossWeightLbs(dto.getGrossWeightLbs());
                        existing.setGrossWeightKg(dto.getGrossWeightLbs().multiply(KG_PER_LB));
                    }
                    if (dto.getNetWeightLbs() != null) {
                        existing.setNetWeightLbs(dto.getNetWeightLbs());
                        existing.setNetWeightKg(dto.getNetWeightLbs().multiply(KG_PER_LB));
                    }
                    if (dto.getStatus() != null) {
                        boolean wasCompleted = isCompletedStatus(existing.getStatus());
                        boolean willBeCompleted = isCompletedStatus(dto.getStatus());
                        existing.setStatus(dto.getStatus());
                        if (!wasCompleted && willBeCompleted) {
                            existing.setCompletedAt(OffsetDateTime.now());
                        }
                    }
                    if (dto.getBuiltAt() != null) existing.setBuiltAt(dto.getBuiltAt());
                    if (dto.getLoadedAt() != null) existing.setLoadedAt(dto.getLoadedAt());
                    if (dto.getNotes() != null) existing.setNotes(dto.getNotes());
                    if (dto.getDestination() != null) existing.setDestination(dto.getDestination());
                    if (dto.getLoadedBy() != null) existing.setLoadedBy(dto.getLoadedBy());
                    if (dto.getWeighedBy() != null) existing.setWeighedBy(dto.getWeighedBy());
                    if (dto.getConfirmedWith() != null) existing.setConfirmedWith(dto.getConfirmedWith());
                    if (enforceOperatorMandatory && !dto.isSkipOperatorValidation()) validateOperatorsPresent(existing);
                    return uldRepository.save(existing);
                })
                .map(saved -> {
                    publishUldUpdated(saved);
                    return saved;
                })
                .map(saved -> {
                    upsertFlightOperator(saved);
                    return saved;
                })
                .map(UldDTO::fromEntity)
                .map(this::enrichWithAwbs);
    }

    @Transactional
    @CacheEvict(value = {"ulds", "uld-awbs"}, allEntries = true)
    public UldDTO transferUld(UUID uldId, UUID destinationFlightId, String reason) {
        Uld uld = uldRepository.findById(uldId)
                .orElseThrow(() -> new IllegalArgumentException("ULD not found: " + uldId));
        uld.setFlightId(destinationFlightId);
        uld.setDispatchedFlightId(null);
        uld.setStatusBeforeDispatch(null);
        String timestamp = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String note = "[" + timestamp + "] Transferido a " + destinationFlightId + ": " + (reason != null ? reason : "");
        if (uld.getNotes() != null) {
            note = note + "\n" + uld.getNotes();
        }
        uld.setNotes(note);
        Uld saved = uldRepository.save(uld);
        ensureFlightOperatorCopy(saved);
        publishUldUpdated(saved);
        return enrichWithAwbs(UldDTO.fromEntity(saved));
    }

    @Transactional
    @CacheEvict(value = {"ulds", "uld-awbs"}, allEntries = true)
    public UldDTO assignFlight(UUID id, UUID flightId) {
        Uld uld = uldRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("ULD not found: " + id));
        uld.setFlightId(flightId);
        if (flightId != null) {
            uld.setDispatchedFlightId(null);
            uld.setStatusBeforeDispatch(null);
        }
        Uld saved = uldRepository.save(uld);
        ensureFlightOperatorCopy(saved);
        publishUldUpdated(saved);

        if (flightId != null) {
            setMawbStatusToLoaded(id);
        }

        return enrichWithAwbs(UldDTO.fromEntity(saved));
    }

    @Transactional
    @CacheEvict(value = {"ulds", "uld-awbs"}, allEntries = true)
    public int dispatchFlight(UUID flightId) {
        if (flightId == null) return 0;
        List<Uld> ulds = uldRepository.findByFlightId(flightId);
        int count = 0;
        for (Uld uld : ulds) {
            uld.setDispatchedFlightId(flightId);
            uld.setStatusBeforeDispatch(uld.getStatus() != null ? uld.getStatus().name() : null);
            if (uld.getStatus() != UldStatus.OFFLOADED && uld.getStatus() != UldStatus.LEFT_BEHIND) {
                uld.setStatus(UldStatus.LOADED);
            }
            uld.setFlightId(null);
            Uld saved = uldRepository.save(uld);
            publishUldUpdated(saved);
            count++;
        }
        log.info("Dispatched flight {}: {} ULD(s) released and snapshotted for potential recovery", flightId, count);
        return count;
    }

    @Transactional
    @CacheEvict(value = {"ulds", "uld-awbs"}, allEntries = true)
    public int recoverFlight(UUID flightId) {
        if (flightId == null) return 0;
        List<Uld> ulds = uldRepository.findByDispatchedFlightId(flightId);
        int count = 0;
        for (Uld uld : ulds) {
            UldStatus restored = null;
            if (uld.getStatusBeforeDispatch() != null) {
                try {
                    restored = UldStatus.valueOf(uld.getStatusBeforeDispatch());
                } catch (IllegalArgumentException e) {
                    log.warn("Estado previo desconocido '{}' para ULD {}, se restaura SEALED",
                            uld.getStatusBeforeDispatch(), uld.getUldNumber());
                }
            }
            uld.setFlightId(flightId);
            uld.setStatus(restored != null ? restored : UldStatus.SEALED);
            uld.setDispatchedFlightId(null);
            uld.setStatusBeforeDispatch(null);
            Uld saved = uldRepository.save(uld);
            ensureFlightOperatorCopy(saved);
            publishUldUpdated(saved);
            count++;
        }
        log.info("Recovered flight {}: {} ULD(s) restored to the manifest", flightId, count);
        return count;
    }

    @Transactional
    @CacheEvict(value = {"ulds", "uld-awbs"}, allEntries = true)
    public boolean delete(UUID id) {
        Optional<Uld> existing = uldRepository.findById(id);
        if (existing.isEmpty()) return false;
        uldRepository.deleteById(id);
        publishUldUpdated(existing.get());
        return true;
    }
}
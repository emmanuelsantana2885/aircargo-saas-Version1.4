package com.aircargo.mawbservice.application.command;

import com.aircargo.common.event.MawbStatusChangedEvent;
import com.aircargo.common.event.MawbUpdatedEvent;
import com.aircargo.mawbservice.application.dto.MawbDTO;
import com.aircargo.mawbservice.application.port.MawbEventPublisher;
import com.aircargo.mawbservice.domain.model.Mawb;
import com.aircargo.mawbservice.domain.model.MawbStatus;
import com.aircargo.mawbservice.domain.repository.MawbRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Lado COMMAND del servicio de MAWBs (paso 2 CQRS): única vía de mutación.
 * Cada comando invalida la caché de lecturas al terminar y publica eventos.
 */
public class MawbCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(MawbCommandHandler.class);

    private final MawbRepository mawbRepository;
    private final ObjectMapper objectMapper;
    private final MawbEventPublisher eventPublisher;

    public MawbCommandHandler(MawbRepository mawbRepository, ObjectMapper objectMapper, MawbEventPublisher eventPublisher) {
        this.mawbRepository = mawbRepository;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    @CacheEvict(value = "mawbs", allEntries = true)
    public MawbDTO create(MawbDTO dto) {
        if (dto.getAwbNumber() == null || dto.getAwbNumber().isBlank()) {
            throw new IllegalArgumentException("AWB number is required");
        }
        Mawb entity = MawbDTO.toEntity(dto);
        if (entity.getStatus() == null) {
            entity.setStatus(MawbStatus.BOOKED);
        }
        Mawb saved = mawbRepository.save(entity);
        return MawbDTO.fromEntity(saved);
    }

    @Transactional
    @CacheEvict(value = "mawbs", allEntries = true)
    public Optional<MawbDTO> update(UUID id, MawbDTO dto) {
        return mawbRepository.findById(id)
                .map(existing -> {
                    if (dto.getAirlineId() != null) existing.setAirlineId(dto.getAirlineId());
                    if (dto.getFlightId() != null) existing.setFlightId(dto.getFlightId());
                    if (dto.getAwbNumber() != null) {
                        if (dto.getAwbNumber().isBlank()) {
                            throw new IllegalArgumentException("AWB number cannot be blank");
                        }
                        existing.setAwbNumber(dto.getAwbNumber());
                    }
                    if (dto.getShipperName() != null) existing.setShipperName(dto.getShipperName());
                    if (dto.getConsigneeName() != null) existing.setConsigneeName(dto.getConsigneeName());
                    if (dto.getOrigin() != null) existing.setOrigin(dto.getOrigin());
                    if (dto.getDestination() != null) existing.setDestination(dto.getDestination());
                    if (dto.getPieces() != null) existing.setPieces(dto.getPieces());
                    if (dto.getReportedWeightKg() != null) existing.setReportedWeightKg(dto.getReportedWeightKg());
                    if (dto.getChargeableWeightKg() != null) existing.setChargeableWeightKg(dto.getChargeableWeightKg());
                    if (dto.getCommodityType() != null) existing.setCommodityType(dto.getCommodityType());
                    if (dto.getStatus() != null) existing.setStatus(dto.getStatus());
                    if (dto.getCashOnly() != null) existing.setCashOnly(dto.getCashOnly());
                    if (dto.getBookedInAcoms() != null) existing.setBookedInAcoms(dto.getBookedInAcoms());
                    if (dto.getDocsProvided() != null) existing.setDocsProvided(dto.getDocsProvided());
                    if (dto.getCustomsCompleted() != null) existing.setCustomsCompleted(dto.getCustomsCompleted());
                    if (dto.getPreBuilt() != null) existing.setPreBuilt(dto.getPreBuilt());
                    if (dto.getLooseTender() != null) existing.setLooseTender(dto.getLooseTender());
                    if (dto.getSupportingDocs() != null) existing.setSupportingDocs(dto.getSupportingDocs());
                    if (dto.getNotes() != null) existing.setNotes(dto.getNotes());
                    try {
                        return mawbRepository.save(existing);
                    } catch (Exception e) {
                        log.error("Error saving MAWB update for {}: {}", id, e.getMessage(), e);
                        throw e;
                    }
                })
                .map(saved -> {
                    publishUpdated(saved);
                    return MawbDTO.fromEntity(saved);
                });
    }

    @Transactional
    @CacheEvict(value = "mawbs", allEntries = true)
    public Optional<MawbDTO> updateStatus(UUID id, MawbStatus status) {
        return mawbRepository.findById(id)
                .map(existing -> {
                    MawbStatus oldStatus = existing.getStatus();
                    existing.setStatus(status);
                    try {
                        Mawb saved = mawbRepository.save(existing);
                        if (oldStatus != status) {
                            eventPublisher.mawbStatusChanged(saved.getId(), saved.getAwbNumber(),
                                    String.valueOf(oldStatus), String.valueOf(status));
                        }
                        return saved;
                    } catch (Exception e) {
                        log.error("Error updating MAWB status for {}: {}", id, e.getMessage(), e);
                        throw e;
                    }
                })
                .map(saved -> {
                    publishUpdated(saved);
                    return MawbDTO.fromEntity(saved);
                });
    }

    private void publishUpdated(Mawb mawb) {
        eventPublisher.mawbUpdated(mawb.getId(), mawb.getAwbNumber(),
                mawb.getCommodityType() != null ? String.valueOf(mawb.getCommodityType()) : null,
                mawb.getStatus() != null ? String.valueOf(mawb.getStatus()) : null,
                mawb.getDestination());
    }

    @Transactional
    @CacheEvict(value = "mawbs", allEntries = true)
    public void updateSupportingDocs(UUID id, Object docs) {
        List<Object> list = toDocList(docs);
        mawbRepository.findById(id).ifPresent(mawb -> {
            try {
                String json = objectMapper.writeValueAsString(list);
                mawb.setSupportingDocs(json);
                mawbRepository.save(mawb);
            } catch (JsonProcessingException e) {
                log.error("Error serializing supporting docs for MAWB {}: {}", id, e.getMessage(), e);
                throw new RuntimeException("Failed to serialize supporting docs", e);
            } catch (Exception e) {
                log.error("Error saving supporting docs for MAWB {}: {}", id, e.getMessage(), e);
                throw e;
            }
        });
    }

    private static List<Object> toDocList(Object docs) {
        if (docs == null) return List.of();
        if (docs instanceof List<?> l) return new ArrayList<>(l);
        if (docs instanceof Map<?, ?> m && m.get("docs") instanceof List<?> inner) {
            return new ArrayList<>(inner);
        }
        return List.of(docs);
    }

    @Transactional
    @CacheEvict(value = "mawbs", allEntries = true)
    public boolean delete(UUID id) {
        if (!mawbRepository.existsById(id)) return false;
        mawbRepository.deleteById(id);
        return true;
    }
}
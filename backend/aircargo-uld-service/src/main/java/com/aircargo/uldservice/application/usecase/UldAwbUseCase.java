package com.aircargo.uldservice.application.usecase;

import com.aircargo.uldservice.application.dto.UldAwbDTO;
import com.aircargo.uldservice.application.port.MawbGateway;
import com.aircargo.uldservice.domain.model.UldAwb;
import com.aircargo.uldservice.domain.repository.UldAwbRepository;
import com.aircargo.uldservice.domain.repository.UldRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Casos de uso de los enlaces ULD ↔ MAWB. */
public class UldAwbUseCase {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UldAwbUseCase.class);

    private final UldAwbRepository uldAwbRepository;
    private final UldRepository uldRepository;
    private final MawbGateway mawbGateway;

    public UldAwbUseCase(UldAwbRepository uldAwbRepository, UldRepository uldRepository, MawbGateway mawbGateway) {
        this.uldAwbRepository = uldAwbRepository;
        this.uldRepository = uldRepository;
        this.mawbGateway = mawbGateway;
    }

    @Cacheable(value = "uld-awbs", key = "{#uldId, #mawbId}")
    public List<UldAwbDTO> getAll(UUID uldId, UUID mawbId) {
        List<UldAwb> results;
        if (uldId != null) {
            results = uldAwbRepository.findByUldId(uldId);
        } else if (mawbId != null) {
            results = uldAwbRepository.findByMawbId(mawbId);
        } else {
            results = uldAwbRepository.findAll();
        }
        return results.stream()
                .map(UldAwbDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Cacheable(value = "uld-awbs", key = "#id")
    public Optional<UldAwbDTO> getById(UUID id) {
        return uldAwbRepository.findById(id)
                .map(UldAwbDTO::fromEntity);
    }

    @Transactional
    @CacheEvict(value = {"uld-awbs", "ulds"}, allEntries = true)
    public UldAwbDTO create(UldAwbDTO dto) {
        if (!uldRepository.existsById(dto.getUldId())) {
            throw new IllegalArgumentException("ULD not found: " + dto.getUldId());
        }
        UldAwb entity = UldAwbDTO.toEntity(dto);
        entity.setId(null);
        UldAwb saved = uldAwbRepository.save(entity);

        // Auto-set MAWB status to LOADED when ULD is assigned to a flight
        if (dto.getMawbId() != null) {
            try {
                uldRepository.findById(dto.getUldId()).ifPresent(uld -> {
                    if (uld.getFlightId() != null) {
                        try {
                            Optional<MawbGateway.MawbRef> mawb = mawbGateway.findById(dto.getMawbId());
                            if (mawb.isPresent()
                                    && ("BOOKED".equals(mawb.get().status()) || "RECEIVED".equals(mawb.get().status()))) {
                                mawbGateway.updateStatus(dto.getMawbId(), "LOADED");
                                log.info("Auto-set MAWB {} to LOADED (ULD-AWB created for flight-assigned ULD)", dto.getMawbId());
                            }
                        } catch (Exception e) {
                            log.warn("Failed to set MAWB {} to LOADED: {}", dto.getMawbId(), e.getMessage());
                        }
                    }
                });
            } catch (Exception e) {
                log.warn("Failed to resolve ULD for MAWB status update: {}", e.getMessage());
            }
        }

        return UldAwbDTO.fromEntity(saved);
    }

    @Transactional
    @CacheEvict(value = {"uld-awbs", "ulds"}, allEntries = true)
    public Optional<UldAwbDTO> update(UUID id, UldAwbDTO dto) {
        return uldAwbRepository.findById(id)
                .map(existing -> {
                    UldAwb updated = UldAwbDTO.toEntity(dto);
                    updated.setId(existing.getId());
                    return uldAwbRepository.save(updated);
                })
                .map(UldAwbDTO::fromEntity);
    }

    @Transactional
    @CacheEvict(value = {"uld-awbs", "ulds"}, allEntries = true)
    public boolean delete(UUID id) {
        if (!uldAwbRepository.existsById(id)) return false;
        uldAwbRepository.deleteById(id);
        return true;
    }
}

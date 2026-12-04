package com.aircargo.uldservice.application.query;

import com.aircargo.common.dto.PageResponse;
import com.aircargo.uldservice.application.dto.UldAwbDTO;
import com.aircargo.uldservice.application.dto.UldDTO;
import com.aircargo.uldservice.domain.model.Uld;
import com.aircargo.uldservice.domain.model.UldAwb;
import com.aircargo.uldservice.domain.model.UldFlightOperator;
import com.aircargo.uldservice.domain.repository.UldAwbRepository;
import com.aircargo.uldservice.domain.repository.UldFlightOperatorRepository;
import com.aircargo.uldservice.domain.repository.UldRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Lado QUERY del ULD (paso 2 CQRS): solo lecturas, cacheadas y sin estado ni
 * efectos. Nunca muta ni publica eventos.
 */
public class UldQueryService {

    private final UldRepository uldRepository;
    private final UldAwbRepository uldAwbRepository;
    private final UldFlightOperatorRepository uldFlightOperatorRepository;

    public UldQueryService(UldRepository uldRepository,
                           UldAwbRepository uldAwbRepository,
                           UldFlightOperatorRepository uldFlightOperatorRepository) {
        this.uldRepository = uldRepository;
        this.uldAwbRepository = uldAwbRepository;
        this.uldFlightOperatorRepository = uldFlightOperatorRepository;
    }

    private UldDTO enrichWithAwbs(UldDTO dto) {
        if (dto == null || dto.getId() == null) return dto;
        List<UldAwbDTO> awbs = uldAwbRepository.findByUldId(dto.getId())
                .stream().map(UldAwbDTO::fromEntity).collect(Collectors.toList());
        dto.setAwbs(awbs);
        return dto;
    }

    private void applyFlightOperator(UldDTO dto) {
        if (dto == null || dto.getId() == null || dto.getFlightId() == null) return;
        uldFlightOperatorRepository.findByUldIdAndFlightId(dto.getId(), dto.getFlightId())
                .ifPresent(op -> {
                    dto.setLoadedBy(op.getLoadedBy());
                    dto.setWeighedBy(op.getWeighedBy());
                    dto.setConfirmedWith(op.getConfirmedWith());
                });
    }

    private void applyFlightOperators(List<UldDTO> dtos, UUID flightId) {
        if (flightId == null || dtos.isEmpty()) return;
        List<UUID> ids = dtos.stream().map(UldDTO::getId).collect(Collectors.toList());
        Map<UUID, UldFlightOperator> byUld = uldFlightOperatorRepository.findByUldIdInAndFlightId(ids, flightId)
                .stream().collect(Collectors.toMap(UldFlightOperator::getUldId, op -> op));
        dtos.forEach(dto -> {
            UldFlightOperator op = byUld.get(dto.getId());
            if (op != null) {
                dto.setLoadedBy(op.getLoadedBy());
                dto.setWeighedBy(op.getWeighedBy());
                dto.setConfirmedWith(op.getConfirmedWith());
            }
        });
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "ulds", key = "{#airlineId, #flightId}")
    public List<UldDTO> getAll(UUID airlineId, UUID flightId) {
        List<Uld> results;
        if (flightId != null) results = uldRepository.findByFlightId(flightId);
        else if (airlineId != null) results = uldRepository.findByAirlineId(airlineId);
        else results = uldRepository.findAll();
        List<UldDTO> dtos = results.stream()
                .map(UldDTO::fromEntity)
                .collect(Collectors.toList());
        List<UUID> uldIds = dtos.stream().map(UldDTO::getId).collect(Collectors.toList());
        if (!uldIds.isEmpty()) {
            List<UldAwb> allAwbs = uldAwbRepository.findByUldIdIn(uldIds);
            Map<UUID, List<UldAwbDTO>> awbMap = allAwbs.stream()
                    .collect(Collectors.groupingBy(
                            UldAwb::getUldId,
                            Collectors.mapping(UldAwbDTO::fromEntity, Collectors.toList())
                    ));
            dtos.forEach(dto -> dto.setAwbs(awbMap.getOrDefault(dto.getId(), List.of())));
        }
        applyFlightOperators(dtos, flightId);
        return dtos;
    }

    @Transactional(readOnly = true)
    public PageResponse<UldDTO> getAll(UUID airlineId, UUID flightId, int page, int size) {
        org.springframework.data.domain.PageRequest pageReq =
                org.springframework.data.domain.PageRequest.of(page, size,
                        org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        Page<Uld> result;
        if (flightId != null) result = uldRepository.findByFlightId(flightId, pageReq);
        else if (airlineId != null) result = uldRepository.findByAirlineId(airlineId, pageReq);
        else result = uldRepository.findAll(pageReq);

        List<UldDTO> dtos = result.getContent().stream()
                .map(UldDTO::fromEntity)
                .collect(Collectors.toList());

        List<UUID> uldIds = dtos.stream().map(UldDTO::getId).collect(Collectors.toList());
        if (!uldIds.isEmpty()) {
            List<UldAwb> allAwbs = uldAwbRepository.findByUldIdIn(uldIds);
            Map<UUID, List<UldAwbDTO>> awbMap = allAwbs.stream()
                    .collect(Collectors.groupingBy(
                            UldAwb::getUldId,
                            Collectors.mapping(UldAwbDTO::fromEntity, Collectors.toList())
                    ));
            dtos.forEach(dto -> dto.setAwbs(awbMap.getOrDefault(dto.getId(), List.of())));
        }

        applyFlightOperators(dtos, flightId);
        return PageResponse.of(dtos, page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "ulds", key = "#id")
    public Optional<UldDTO> getById(UUID id) {
        return uldRepository.findById(id)
                .map(UldDTO::fromEntity)
                .map(dto -> {
                    applyFlightOperator(dto);
                    return dto;
                })
                .map(this::enrichWithAwbs);
    }
}
package com.aircargo.flightservice.application.usecase;

import com.aircargo.flightservice.application.dto.AirlineDTO;
import com.aircargo.flightservice.domain.model.Airline;
import com.aircargo.flightservice.domain.repository.AirlineRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class AirlineUseCase {

    private final AirlineRepository airlineRepository;

    public AirlineUseCase(AirlineRepository airlineRepository) {
        this.airlineRepository = airlineRepository;
    }

    public List<AirlineDTO> getAll() {
        return airlineRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public Optional<AirlineDTO> getById(UUID id) {
        return airlineRepository.findById(id).map(this::toDTO);
    }

    public Optional<AirlineDTO> getByCode(String code) {
        return airlineRepository.findByCode(code).map(this::toDTO);
    }

    public AirlineDTO create(AirlineDTO dto) {
        if (airlineRepository.existsByCode(dto.getCode())) {
            throw new IllegalArgumentException("Ya existe una aerolínea con el código: " + dto.getCode());
        }
        Airline entity = new Airline(
            null,
            dto.getCode(),
            dto.getName(),
            dto.getIataCode(),
            dto.getCountry(),
            dto.getIsActive() != null ? dto.getIsActive() : true
        );
        Airline saved = airlineRepository.save(entity);
        return toDTO(saved);
    }

    public Optional<AirlineDTO> update(UUID id, AirlineDTO dto) {
        Airline entity = airlineRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Aerolínea no encontrada con ID: " + id));

        if (dto.getCode() != null && !dto.getCode().equals(entity.getCode())) {
            if (airlineRepository.existsByCode(dto.getCode())) {
                throw new IllegalArgumentException("Ya existe una aerolínea con el código: " + dto.getCode());
            }
            entity.setCode(dto.getCode());
        }
        if (dto.getName() != null) entity.setName(dto.getName());
        if (dto.getIataCode() != null) entity.setIataCode(dto.getIataCode());
        if (dto.getCountry() != null) entity.setCountry(dto.getCountry());
        if (dto.getIsActive() != null) entity.setIsActive(dto.getIsActive());

        Airline saved = airlineRepository.save(entity);
        return Optional.of(toDTO(saved));
    }

    public boolean delete(UUID id) {
        if (!airlineRepository.findById(id).isPresent()) return false;
        airlineRepository.deleteById(id);
        return true;
    }

    private AirlineDTO toDTO(Airline airline) {
        AirlineDTO dto = new AirlineDTO();
        dto.setId(airline.getId());
        dto.setCode(airline.getCode());
        dto.setName(airline.getName());
        dto.setIataCode(airline.getIataCode());
        dto.setCountry(airline.getCountry());
        dto.setIsActive(airline.getIsActive());
        dto.setCreatedAt(airline.getCreatedAt());
        dto.setUpdatedAt(airline.getUpdatedAt());
        return dto;
    }
}

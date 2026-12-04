package com.aircargo.flightservice.application.command;

import com.aircargo.flightservice.application.dto.FlightDTO;
import com.aircargo.flightservice.application.mapper.FlightMapper;
import com.aircargo.flightservice.domain.model.Flight;
import com.aircargo.flightservice.domain.repository.FlightRepository;
import com.aircargo.common.event.DomainEvent;
import com.aircargo.common.event.EventStore;
import org.springframework.cache.annotation.CacheEvict;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Lado COMMAND del servicio de vuelos (paso 2 CQRS): única vía de mutación.
 * Cada comando invalida la caché de lecturas al terminar.
 */
public class FlightCommandHandler {

    private final FlightRepository flightRepository;
    private final EventStore eventStore;

    public FlightCommandHandler(FlightRepository flightRepository, EventStore eventStore) {
        this.flightRepository = flightRepository;
        this.eventStore = eventStore;
    }

    @CacheEvict(value = "flights", allEntries = true)
    public FlightDTO create(FlightDTO dto) {
        dto.setStatus(FlightMapper.normalizeStatus(dto.getStatus()));
        Flight saved = flightRepository.save(FlightMapper.toEntity(dto));
        eventStore.append(new DomainEvent(
                UUID.randomUUID(), "Flight", saved.getId().toString(), "FlightCreated",
                "{\"flightNumber\":\"" + (saved.getFlightNumber() == null ? "" : saved.getFlightNumber()) + "\",\"status\":\"" + saved.getStatus() + "\"}",
                1, null, null, OffsetDateTime.now()));
        return FlightMapper.toDTO(saved);
    }

    @CacheEvict(value = "flights", allEntries = true)
    public Optional<FlightDTO> update(UUID id, FlightDTO dto) {
        return flightRepository.findById(id).map(existing -> {
            if (dto.getAirlineId() != null) existing.setAirlineId(dto.getAirlineId());
            if (dto.getFlightNumber() != null) existing.setFlightNumber(dto.getFlightNumber());
            if (dto.getOrigin() != null) existing.setOrigin(dto.getOrigin());
            if (dto.getDestination() != null) existing.setDestination(dto.getDestination());
            if (dto.getAircraftReg() != null) existing.setAircraftReg(dto.getAircraftReg());
            if (dto.getAircraftType() != null) existing.setAircraftType(dto.getAircraftType());
            if (dto.getFlightDate() != null) existing.setFlightDate(dto.getFlightDate());
            if (dto.getStatus() != null) existing.setStatus(FlightMapper.normalizeStatus(dto.getStatus()));
            if (dto.getMaxPayloadKg() != null) existing.setMaxPayloadKg(dto.getMaxPayloadKg());
            if (dto.getTotalPositions() != null) existing.setTotalPositions(dto.getTotalPositions());
            if (dto.getNotes() != null) existing.setNotes(dto.getNotes());
            Flight saved = flightRepository.save(existing);
            int nextVersion = eventStore.currentVersion("Flight", saved.getId().toString()) + 1;
            eventStore.append(new DomainEvent(
                    UUID.randomUUID(), "Flight", saved.getId().toString(), "FlightUpdated",
                    "{\"flightNumber\":\"" + (saved.getFlightNumber() == null ? "" : saved.getFlightNumber()) + "\",\"status\":\"" + saved.getStatus() + "\"}",
                    nextVersion, null, null, OffsetDateTime.now()));
            return FlightMapper.toDTO(saved);
        });
    }

    @CacheEvict(value = "flights", allEntries = true)
    public Optional<FlightDTO> updateStatus(UUID id, String status) {
        return flightRepository.findById(id).map(flight -> {
            flight.setStatus(FlightMapper.normalizeStatus(status));
            Flight saved = flightRepository.save(flight);
            int nextVersion = eventStore.currentVersion("Flight", saved.getId().toString()) + 1;
            eventStore.append(new DomainEvent(
                    UUID.randomUUID(), "Flight", saved.getId().toString(), "FlightStatusChanged",
                    "{\"status\":\"" + saved.getStatus() + "\"}",
                    nextVersion, null, null, OffsetDateTime.now()));
            return FlightMapper.toDTO(saved);
        });
    }

    @CacheEvict(value = "flights", allEntries = true)
    public boolean delete(UUID id) {
        if (!flightRepository.existsById(id)) return false;
        int nextVersion = eventStore.currentVersion("Flight", id.toString()) + 1;
        eventStore.append(new DomainEvent(
                UUID.randomUUID(), "Flight", id.toString(), "FlightDeleted",
                "{\"id\":\"" + id + "\"}",
                nextVersion, null, null, OffsetDateTime.now()));
        flightRepository.deleteById(id);
        return true;
    }
}

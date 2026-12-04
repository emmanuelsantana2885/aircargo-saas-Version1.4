package com.aircargo.flightservice.infrastructure.persistence;

import com.aircargo.flightservice.application.dto.FlightDTO;
import com.aircargo.flightservice.domain.model.Flight;
import com.aircargo.flightservice.domain.model.FlightStatus;
import com.aircargo.flightservice.domain.repository.FlightRepository;
import com.aircargo.flightservice.infrastructure.persistence.entity.FlightJpaEntity;
import com.aircargo.flightservice.infrastructure.persistence.repository.FlightJpaRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class FlightJpaAdapter implements FlightRepository {

    private final FlightJpaRepository jpaRepository;

    public FlightJpaAdapter(FlightJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    @CacheEvict(value = "flights", allEntries = true)
    public Flight save(Flight flight) {
        FlightJpaEntity entity = toEntity(flight);
        FlightJpaEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "flights", key = "#id")
    public Optional<Flight> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flight> findByAirlineId(UUID airlineId) {
        return jpaRepository.findByAirlineId(airlineId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flight> findByAirlineIdAndFlightDate(UUID airlineId, LocalDate flightDate) {
        return jpaRepository.findByAirlineIdAndFlightDate(airlineId, flightDate).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flight> findByAirlineIdAndStatus(UUID airlineId, String status) {
        return jpaRepository.findByAirlineIdAndStatus(airlineId, toStatus(status)).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flight> findByAirlineIdAndFlightNumber(UUID airlineId, String flightNumber) {
        return jpaRepository.findByAirlineIdAndFlightNumber(airlineId, flightNumber).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Flight> findByAirlineId(UUID airlineId, Pageable pageable) {
        return jpaRepository.findByAirlineId(airlineId, pageable).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Flight> findByAirlineIdAndFlightDate(UUID airlineId, LocalDate flightDate, Pageable pageable) {
        return jpaRepository.findByAirlineIdAndFlightDate(airlineId, flightDate, pageable).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Flight> findByAirlineIdAndStatus(UUID airlineId, String status, Pageable pageable) {
        return jpaRepository.findByAirlineIdAndStatus(airlineId, toStatus(status), pageable).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Flight> findByAirlineIdAndFlightNumber(UUID airlineId, String flightNumber, Pageable pageable) {
        return jpaRepository.findByAirlineIdAndFlightNumber(airlineId, flightNumber, pageable).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flight> findAll() {
        return jpaRepository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    @Transactional
    @CacheEvict(value = "flights", allEntries = true)
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Flight> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return jpaRepository.count();
    }

    private FlightJpaEntity toEntity(Flight flight) {
        FlightJpaEntity entity = new FlightJpaEntity();
        entity.setId(flight.getId());
        entity.setAirlineId(flight.getAirlineId());
        entity.setFlightNumber(flight.getFlightNumber());
        entity.setOrigin(flight.getOrigin());
        entity.setDestination(flight.getDestination());
        entity.setAircraftReg(flight.getAircraftReg());
        entity.setAircraftType(flight.getAircraftType() != null ? com.aircargo.common.entity.AircraftType.valueOf(flight.getAircraftType()) : null);
        entity.setFlightDate(flight.getFlightDate());
        entity.setStatus(toStatus(flight.getStatus()));
        entity.setMaxPayloadKg(flight.getMaxPayloadKg());
        entity.setTotalPositions(flight.getTotalPositions());
        entity.setNotes(flight.getNotes());
        entity.setCreatedAt(flight.getCreatedAt());
        entity.setUpdatedAt(flight.getUpdatedAt());
        return entity;
    }

    /** El dominio maneja el estado como texto; el enum vive en el mapeo JPA (columna flight_status). */
    private static FlightStatus toStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return FlightStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado de vuelo inválido: " + status);
        }
    }

    private Flight toDomain(FlightJpaEntity entity) {
        Flight flight = new Flight();
        flight.setId(entity.getId());
        flight.setAirlineId(entity.getAirlineId());
        flight.setFlightNumber(entity.getFlightNumber());
        flight.setOrigin(entity.getOrigin());
        flight.setDestination(entity.getDestination());
        flight.setAircraftReg(entity.getAircraftReg());
        flight.setAircraftType(entity.getAircraftType() != null ? entity.getAircraftType().name() : null);
        flight.setFlightDate(entity.getFlightDate());
        flight.setStatus(entity.getStatus() != null ? entity.getStatus().name() : null);
        flight.setMaxPayloadKg(entity.getMaxPayloadKg());
        flight.setTotalPositions(entity.getTotalPositions());
        flight.setNotes(entity.getNotes());
        flight.setCreatedAt(entity.getCreatedAt());
        flight.setUpdatedAt(entity.getUpdatedAt());
        return flight;
    }
}

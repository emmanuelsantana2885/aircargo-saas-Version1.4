package com.aircargo.flightservice.application.mapper;

import com.aircargo.flightservice.application.dto.FlightDTO;
import com.aircargo.flightservice.domain.model.Flight;
import com.aircargo.flightservice.domain.model.FlightStatus;

/**
 * Mapeo DTO↔dominio y normalización de estado compartidos por los lados
 * command y query del servicio de vuelos (paso 2 CQRS).
 */
public final class FlightMapper {

    private FlightMapper() {}

    /** Normaliza y valida el estado contra el enum de dominio (no persiste nada). */
    public static String normalizeStatus(String status) {
        if (status == null) return null;
        try {
            return FlightStatus.valueOf(status.trim().toUpperCase()).name();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado de vuelo inválido: " + status);
        }
    }

    public static FlightDTO toDTO(Flight flight) {
        FlightDTO dto = new FlightDTO();
        dto.setId(flight.getId());
        dto.setAirlineId(flight.getAirlineId());
        dto.setFlightNumber(flight.getFlightNumber());
        dto.setOrigin(flight.getOrigin());
        dto.setDestination(flight.getDestination());
        dto.setAircraftReg(flight.getAircraftReg());
        dto.setAircraftType(flight.getAircraftType());
        dto.setFlightDate(flight.getFlightDate());
        dto.setStatus(flight.getStatus());
        dto.setMaxPayloadKg(flight.getMaxPayloadKg());
        dto.setTotalPositions(flight.getTotalPositions());
        dto.setNotes(flight.getNotes());
        dto.setCreatedAt(flight.getCreatedAt());
        dto.setUpdatedAt(flight.getUpdatedAt());
        return dto;
    }

    public static Flight toEntity(FlightDTO dto) {
        Flight entity = new Flight();
        entity.setId(dto.getId());
        entity.setAirlineId(dto.getAirlineId());
        entity.setFlightNumber(dto.getFlightNumber());
        entity.setOrigin(dto.getOrigin());
        entity.setDestination(dto.getDestination());
        entity.setAircraftReg(dto.getAircraftReg());
        entity.setAircraftType(dto.getAircraftType());
        entity.setFlightDate(dto.getFlightDate());
        entity.setStatus(dto.getStatus());
        entity.setMaxPayloadKg(dto.getMaxPayloadKg());
        entity.setTotalPositions(dto.getTotalPositions());
        entity.setNotes(dto.getNotes());
        return entity;
    }
}

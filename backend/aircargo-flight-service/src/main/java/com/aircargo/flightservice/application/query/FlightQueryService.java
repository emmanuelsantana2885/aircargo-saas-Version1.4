package com.aircargo.flightservice.application.query;

import com.aircargo.common.dto.PageResponse;
import com.aircargo.flightservice.application.dto.FlightDTO;
import com.aircargo.flightservice.application.mapper.FlightMapper;
import com.aircargo.flightservice.domain.model.Flight;
import com.aircargo.flightservice.domain.repository.FlightRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Lado QUERY del servicio de vuelos (paso 2 CQRS): solo lecturas, cacheadas y
 * sin estado ni efectos. Nunca muta ni publica eventos.
 */
public class FlightQueryService {

    private final FlightRepository flightRepository;

    public FlightQueryService(FlightRepository flightRepository) {
        this.flightRepository = flightRepository;
    }

    @Cacheable(value = "flights", key = "'list:' + (#airlineId == null ? 'all' : #airlineId.toString()) + ':' + #flightDate + ':' + #status + ':' + #flightNumber")
    public List<FlightDTO> getAll(UUID airlineId, LocalDate flightDate, String status, String flightNumber) {
        String normalized = FlightMapper.normalizeStatus(status);
        List<Flight> results;
        if (flightNumber != null && airlineId != null) {
            results = flightRepository.findByAirlineIdAndFlightNumber(airlineId, flightNumber);
        } else if (flightDate != null && airlineId != null) {
            results = flightRepository.findByAirlineIdAndFlightDate(airlineId, flightDate);
        } else if (normalized != null && airlineId != null) {
            results = flightRepository.findByAirlineIdAndStatus(airlineId, normalized);
        } else if (airlineId != null) {
            results = flightRepository.findByAirlineId(airlineId);
        } else {
            results = flightRepository.findAll();
        }
        List<FlightDTO> dtos = new ArrayList<>();
        for (Flight f : results) {
            dtos.add(FlightMapper.toDTO(f));
        }
        return dtos;
    }

    public PageResponse<FlightDTO> getAll(UUID airlineId, LocalDate flightDate, String status,
                                          String flightNumber, int page, int size) {
        String normalized = FlightMapper.normalizeStatus(status);
        PageRequest pageReq = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "flightDate"));
        Page<Flight> results;
        if (flightNumber != null && airlineId != null) {
            results = flightRepository.findByAirlineIdAndFlightNumber(airlineId, flightNumber, pageReq);
        } else if (flightDate != null && airlineId != null) {
            results = flightRepository.findByAirlineIdAndFlightDate(airlineId, flightDate, pageReq);
        } else if (normalized != null && airlineId != null) {
            results = flightRepository.findByAirlineIdAndStatus(airlineId, normalized, pageReq);
        } else if (airlineId != null) {
            results = flightRepository.findByAirlineId(airlineId, pageReq);
        } else {
            results = flightRepository.findAll(pageReq);
        }
        List<FlightDTO> dtos = new ArrayList<>();
        for (Flight f : results.getContent()) {
            dtos.add(FlightMapper.toDTO(f));
        }
        return PageResponse.of(dtos, page, size, results.getTotalElements());
    }

    @Cacheable(value = "flights", key = "'id:' + #id")
    public Optional<FlightDTO> getById(UUID id) {
        return flightRepository.findById(id).map(FlightMapper::toDTO);
    }

    public Optional<FlightDTO> getByAirlineIdAndFlightNumber(UUID airlineId, String flightNumber) {
        List<Flight> flights = flightRepository.findByAirlineIdAndFlightNumber(airlineId, flightNumber);
        if (flights.isEmpty()) return Optional.empty();
        return Optional.of(FlightMapper.toDTO(flights.get(0)));
    }
}

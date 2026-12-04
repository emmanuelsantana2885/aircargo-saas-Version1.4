package com.aircargo.bookingservice.application.query;

import com.aircargo.bookingservice.application.dto.BookingDTO;
import com.aircargo.bookingservice.application.mapper.BookingMapper;
import com.aircargo.bookingservice.domain.model.Booking;
import com.aircargo.bookingservice.domain.repository.BookingRepository;
import com.aircargo.common.dto.PageResponse;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Lado QUERY del servicio de bookings (paso 2 CQRS): solo lecturas, cacheadas,
 * sin efectos ni publicación de eventos.
 */
public class BookingQueryService {

    private final BookingRepository bookingRepository;

    public BookingQueryService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Cacheable(value = "bookings", key = "'list:' + (#airlineId == null ? 'all' : #airlineId.toString()) + ':' + (#flightId == null ? 'all' : #flightId.toString())")
    public List<BookingDTO> getAll(UUID airlineId, UUID flightId) {
        List<Booking> results;
        if (flightId != null) {
            results = bookingRepository.findByFlightId(flightId);
        } else if (airlineId != null) {
            results = bookingRepository.findByAirlineId(airlineId);
        } else {
            results = bookingRepository.findAll();
        }
        List<BookingDTO> dtos = new ArrayList<>();
        for (Booking b : results) {
            dtos.add(BookingMapper.toDTO(b));
        }
        return dtos;
    }

    public PageResponse<BookingDTO> getAll(UUID airlineId, UUID flightId, int page, int size) {
        PageRequest pageReq = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Booking> results;
        if (flightId != null) {
            results = bookingRepository.findByFlightId(flightId, pageReq);
        } else if (airlineId != null) {
            results = bookingRepository.findByAirlineId(airlineId, pageReq);
        } else {
            results = bookingRepository.findAll(pageReq);
        }
        List<BookingDTO> dtos = new ArrayList<>();
        for (Booking f : results.getContent()) {
            dtos.add(BookingMapper.toDTO(f));
        }
        return PageResponse.of(dtos, page, size, results.getTotalElements());
    }

    @Cacheable(value = "bookings", key = "'id:' + #id")
    public Optional<BookingDTO> getById(UUID id) {
        return bookingRepository.findById(id).map(BookingMapper::toDTO);
    }

    public Optional<BookingDTO> findByMawbId(UUID mawbId) {
        return bookingRepository.findByMawbId(mawbId).stream().findFirst().map(BookingMapper::toDTO);
    }

    public List<BookingDTO> getByFlightId(UUID flightId) {
        return bookingRepository.findByFlightId(flightId).stream()
                .map(BookingMapper::toDTO)
                .toList();
    }
}

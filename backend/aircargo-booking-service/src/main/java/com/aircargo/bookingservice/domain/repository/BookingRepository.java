package com.aircargo.bookingservice.domain.repository;

import com.aircargo.bookingservice.domain.model.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository {

    List<Booking> findByMawbId(UUID mawbId);

    List<Booking> findByFlightId(UUID flightId);

    List<Booking> findByAirlineId(UUID airlineId);

    Page<Booking> findByFlightId(UUID flightId, Pageable pageable);

    Page<Booking> findByAirlineId(UUID airlineId, Pageable pageable);

    Page<Booking> findAll(Pageable pageable);

    List<Booking> findAll();

    Optional<Booking> findById(UUID id);

    boolean existsById(UUID id);

    void deleteById(UUID id);

    long count();

    Booking save(Booking booking);
}

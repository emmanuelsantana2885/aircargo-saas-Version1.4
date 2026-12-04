package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.Booking;

import java.util.List;
import java.util.UUID;

/** Puerto de persistencia de reservas. */
public interface BookingRepository {
    List<Booking> findAll();

    List<Booking> findByFlightId(UUID flightId);
}

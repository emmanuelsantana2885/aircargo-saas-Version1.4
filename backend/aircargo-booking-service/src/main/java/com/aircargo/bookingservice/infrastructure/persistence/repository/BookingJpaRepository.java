package com.aircargo.bookingservice.infrastructure.persistence.repository;

import com.aircargo.bookingservice.infrastructure.persistence.entity.BookingJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingJpaRepository extends JpaRepository<BookingJpaEntity, UUID> {

    List<BookingJpaEntity> findByMawbId(UUID mawbId);

    List<BookingJpaEntity> findByFlightId(UUID flightId);

    List<BookingJpaEntity> findByAirlineId(UUID airlineId);

    Page<BookingJpaEntity> findByFlightId(UUID flightId, Pageable pageable);

    Page<BookingJpaEntity> findByAirlineId(UUID airlineId, Pageable pageable);

    Page<BookingJpaEntity> findAll(Pageable pageable);
}

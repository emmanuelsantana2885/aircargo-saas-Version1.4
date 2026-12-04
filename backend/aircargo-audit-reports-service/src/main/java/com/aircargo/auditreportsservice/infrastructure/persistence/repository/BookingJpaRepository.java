package com.aircargo.auditreportsservice.infrastructure.persistence.repository;

import com.aircargo.auditreportsservice.infrastructure.persistence.entity.BookingJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BookingJpaRepository extends JpaRepository<BookingJpaEntity, UUID> {
    List<BookingJpaEntity> findByFlightId(UUID flightId);
}

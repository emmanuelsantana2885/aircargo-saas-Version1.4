package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.common.entity.Airline;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AirlineJpaRepository extends JpaRepository<Airline, UUID> {
    Optional<Airline> findByCode(String code);
}

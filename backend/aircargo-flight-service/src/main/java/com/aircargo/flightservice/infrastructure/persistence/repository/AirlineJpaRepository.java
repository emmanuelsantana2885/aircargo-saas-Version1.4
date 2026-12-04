package com.aircargo.flightservice.infrastructure.persistence.repository;

import com.aircargo.flightservice.infrastructure.persistence.entity.AirlineJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AirlineJpaRepository extends JpaRepository<AirlineJpaEntity, UUID> {

    Optional<AirlineJpaEntity> findByCode(String code);

    boolean existsByCode(String code);
}

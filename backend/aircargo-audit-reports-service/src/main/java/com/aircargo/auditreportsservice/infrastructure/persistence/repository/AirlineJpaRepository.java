package com.aircargo.auditreportsservice.infrastructure.persistence.repository;

import com.aircargo.auditreportsservice.infrastructure.persistence.entity.AirlineJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AirlineJpaRepository extends JpaRepository<AirlineJpaEntity, UUID> {
}

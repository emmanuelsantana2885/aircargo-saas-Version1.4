package com.aircargo.authservice.infrastructure.persistence.repository;

import com.aircargo.authservice.infrastructure.persistence.entity.MfaPolicyJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MfaPolicyJpaRepository extends JpaRepository<MfaPolicyJpaEntity, Integer> {
}
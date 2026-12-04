package com.aircargo.auditreportsservice.infrastructure.persistence.repository;

import com.aircargo.auditreportsservice.infrastructure.persistence.entity.MawbJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface MawbJpaRepository extends JpaRepository<MawbJpaEntity, UUID> {
}

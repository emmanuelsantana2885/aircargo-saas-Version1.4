package com.aircargo.warehouseservice.infrastructure.persistence.repository;

import com.aircargo.warehouseservice.infrastructure.persistence.entity.ReceiptCalcConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReceiptCalcConfigJpaRepository extends JpaRepository<ReceiptCalcConfigJpaEntity, UUID> {

    Optional<ReceiptCalcConfigJpaEntity> findTopByAirlineId(UUID airlineId);

    Optional<ReceiptCalcConfigJpaEntity> findTopByAirlineIdIsNull();

    List<ReceiptCalcConfigJpaEntity> findAllByOrderByAirlineIdAscIdAsc();

    void deleteByAirlineId(UUID airlineId);
}
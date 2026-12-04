package com.aircargo.auditreportsservice.infrastructure.persistence.repository;

import com.aircargo.auditreportsservice.infrastructure.persistence.entity.WarehouseReceiptJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WarehouseReceiptJpaRepository extends JpaRepository<WarehouseReceiptJpaEntity, UUID> {
    List<WarehouseReceiptJpaEntity> findBySupersededFalse();
}

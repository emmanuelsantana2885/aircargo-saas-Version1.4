package com.aircargo.warehouseservice.infrastructure.persistence.repository;

import com.aircargo.warehouseservice.infrastructure.persistence.entity.ReceiptFormConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReceiptFormConfigJpaRepository extends JpaRepository<ReceiptFormConfigJpaEntity, UUID> {

    /** The settings table holds a single row, so this simply returns it. */
    Optional<ReceiptFormConfigJpaEntity> findFirstByOrderByUpdatedAtAsc();
}

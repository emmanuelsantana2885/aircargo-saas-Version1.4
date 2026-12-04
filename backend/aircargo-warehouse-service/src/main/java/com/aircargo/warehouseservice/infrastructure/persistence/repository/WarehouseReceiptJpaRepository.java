package com.aircargo.warehouseservice.infrastructure.persistence.repository;

import com.aircargo.warehouseservice.infrastructure.persistence.entity.WarehouseReceiptJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WarehouseReceiptJpaRepository extends JpaRepository<WarehouseReceiptJpaEntity, UUID> {
    List<WarehouseReceiptJpaEntity> findByMawbId(UUID mawbId);
    Page<WarehouseReceiptJpaEntity> findByMawbId(UUID mawbId, Pageable pageable);

    List<WarehouseReceiptJpaEntity> findBySupersededFalse();
    Page<WarehouseReceiptJpaEntity> findBySupersededFalse(Pageable pageable);

    List<WarehouseReceiptJpaEntity> findByCreatedAtAfter(OffsetDateTime since);
    Page<WarehouseReceiptJpaEntity> findByCreatedAtAfter(OffsetDateTime since, Pageable pageable);

    List<WarehouseReceiptJpaEntity> findByMawbIdAndStatusAndSupersededFalse(UUID mawbId, String status);
    Optional<WarehouseReceiptJpaEntity> findFirstByMawbIdAndStatusAndSupersededFalseOrderByCreatedAtDesc(UUID mawbId, String status);

    @Modifying
    @Query("UPDATE WarehouseReceiptJpaEntity r SET r.superseded = true WHERE r.mawbId = :mawbId AND r.id <> :excludeId")
    void supersedeAllByMawbId(UUID mawbId, UUID excludeId);

    @Modifying
    @Query("UPDATE WarehouseReceiptJpaEntity r SET r.superseded = true WHERE r.mawbId = :mawbId")
    void supersedeAllByMawbId(UUID mawbId);
}
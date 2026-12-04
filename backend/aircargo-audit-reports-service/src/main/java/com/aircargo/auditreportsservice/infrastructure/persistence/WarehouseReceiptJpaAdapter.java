package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.WarehouseReceipt;
import com.aircargo.auditreportsservice.domain.repository.WarehouseReceiptRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.WarehouseReceiptJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.WarehouseReceiptJpaRepository;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class WarehouseReceiptJpaAdapter implements WarehouseReceiptRepository {

    private final WarehouseReceiptJpaRepository jpaRepository;

    public WarehouseReceiptJpaAdapter(WarehouseReceiptJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static WarehouseReceipt toDomain(WarehouseReceiptJpaEntity entity) {
        if (entity == null) return null;
        WarehouseReceipt d = new WarehouseReceipt();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static WarehouseReceiptJpaEntity toEntity(WarehouseReceipt d) {
        if (d == null) return null;
        WarehouseReceiptJpaEntity e = new WarehouseReceiptJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseReceipt> findAll() {
        return jpaRepository.findAll().stream().map(WarehouseReceiptJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseReceipt> findBySupersededFalse() {
        return jpaRepository.findBySupersededFalse().stream().map(WarehouseReceiptJpaAdapter::toDomain).toList();
    }

}
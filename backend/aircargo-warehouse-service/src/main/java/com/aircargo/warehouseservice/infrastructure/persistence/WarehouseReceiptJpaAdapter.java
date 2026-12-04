package com.aircargo.warehouseservice.infrastructure.persistence;

import com.aircargo.warehouseservice.domain.model.WarehouseReceipt;
import com.aircargo.warehouseservice.domain.repository.WarehouseReceiptRepository;
import com.aircargo.warehouseservice.infrastructure.persistence.entity.WarehouseReceiptJpaEntity;
import com.aircargo.warehouseservice.infrastructure.persistence.repository.WarehouseReceiptJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA del puerto de recibos: traduce entre el modelo de dominio y el mapeo relacional. */
@Repository
public class WarehouseReceiptJpaAdapter implements WarehouseReceiptRepository {

    private final WarehouseReceiptJpaRepository jpaRepository;

    public WarehouseReceiptJpaAdapter(WarehouseReceiptJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static WarehouseReceipt toDomain(WarehouseReceiptJpaEntity entity) {
        if (entity == null) return null;
        WarehouseReceipt receipt = new WarehouseReceipt();
        BeanUtils.copyProperties(entity, receipt);
        return receipt;
    }

    private static WarehouseReceiptJpaEntity toEntity(WarehouseReceipt receipt) {
        if (receipt == null) return null;
        WarehouseReceiptJpaEntity entity = new WarehouseReceiptJpaEntity();
        BeanUtils.copyProperties(receipt, entity);
        return entity;
    }

    @Override
    @Transactional
    public WarehouseReceipt save(WarehouseReceipt receipt) {
        return toDomain(jpaRepository.save(toEntity(receipt)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WarehouseReceipt> findById(UUID id) {
        return jpaRepository.findById(id).map(WarehouseReceiptJpaAdapter::toDomain);
    }

    @Override
    @Transactional
    public void delete(WarehouseReceipt receipt) {
        jpaRepository.delete(toEntity(receipt));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseReceipt> findByMawbId(UUID mawbId) {
        return jpaRepository.findByMawbId(mawbId).stream().map(WarehouseReceiptJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WarehouseReceipt> findByMawbId(UUID mawbId, Pageable pageable) {
        return jpaRepository.findByMawbId(mawbId, pageable).map(WarehouseReceiptJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseReceipt> findBySupersededFalse() {
        return jpaRepository.findBySupersededFalse().stream().map(WarehouseReceiptJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WarehouseReceipt> findBySupersededFalse(Pageable pageable) {
        return jpaRepository.findBySupersededFalse(pageable).map(WarehouseReceiptJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseReceipt> findByCreatedAtAfter(OffsetDateTime since) {
        return jpaRepository.findByCreatedAtAfter(since).stream().map(WarehouseReceiptJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WarehouseReceipt> findByCreatedAtAfter(OffsetDateTime since, Pageable pageable) {
        return jpaRepository.findByCreatedAtAfter(since, pageable).map(WarehouseReceiptJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseReceipt> findByMawbIdAndStatusAndSupersededFalse(UUID mawbId, String status) {
        return jpaRepository.findByMawbIdAndStatusAndSupersededFalse(mawbId, status).stream()
                .map(WarehouseReceiptJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WarehouseReceipt> findFirstByMawbIdAndStatusAndSupersededFalseOrderByCreatedAtDesc(UUID mawbId, String status) {
        return jpaRepository.findFirstByMawbIdAndStatusAndSupersededFalseOrderByCreatedAtDesc(mawbId, status)
                .map(WarehouseReceiptJpaAdapter::toDomain);
    }

    @Override
    @Transactional
    public void supersedeAllByMawbId(UUID mawbId, UUID excludeId) {
        jpaRepository.supersedeAllByMawbId(mawbId, excludeId);
    }

    @Override
    @Transactional
    public void supersedeAllByMawbId(UUID mawbId) {
        jpaRepository.supersedeAllByMawbId(mawbId);
    }
}

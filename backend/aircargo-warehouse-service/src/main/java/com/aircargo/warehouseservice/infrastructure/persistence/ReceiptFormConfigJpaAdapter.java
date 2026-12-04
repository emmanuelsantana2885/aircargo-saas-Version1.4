package com.aircargo.warehouseservice.infrastructure.persistence;

import com.aircargo.warehouseservice.domain.model.ReceiptFormConfig;
import com.aircargo.warehouseservice.domain.repository.ReceiptFormConfigRepository;
import com.aircargo.warehouseservice.infrastructure.persistence.entity.ReceiptFormConfigJpaEntity;
import com.aircargo.warehouseservice.infrastructure.persistence.repository.ReceiptFormConfigJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Adaptador JPA del puerto de configuración del formulario de recibo. */
@Repository
public class ReceiptFormConfigJpaAdapter implements ReceiptFormConfigRepository {

    private final ReceiptFormConfigJpaRepository jpaRepository;

    public ReceiptFormConfigJpaAdapter(ReceiptFormConfigJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static ReceiptFormConfig toDomain(ReceiptFormConfigJpaEntity entity) {
        if (entity == null) return null;
        ReceiptFormConfig config = new ReceiptFormConfig();
        BeanUtils.copyProperties(entity, config);
        return config;
    }

    private static ReceiptFormConfigJpaEntity toEntity(ReceiptFormConfig config) {
        if (config == null) return null;
        ReceiptFormConfigJpaEntity entity = new ReceiptFormConfigJpaEntity();
        BeanUtils.copyProperties(config, entity);
        return entity;
    }

    @Override
    @Transactional
    public ReceiptFormConfig save(ReceiptFormConfig config) {
        return toDomain(jpaRepository.save(toEntity(config)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReceiptFormConfig> findFirstByOrderByUpdatedAtAsc() {
        return jpaRepository.findFirstByOrderByUpdatedAtAsc().map(ReceiptFormConfigJpaAdapter::toDomain);
    }
}

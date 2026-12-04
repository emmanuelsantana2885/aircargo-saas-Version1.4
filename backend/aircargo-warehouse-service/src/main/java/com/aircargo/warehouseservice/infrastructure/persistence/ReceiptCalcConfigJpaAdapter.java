package com.aircargo.warehouseservice.infrastructure.persistence;

import com.aircargo.warehouseservice.domain.model.ReceiptCalcConfig;
import com.aircargo.warehouseservice.domain.repository.ReceiptCalcConfigRepository;
import com.aircargo.warehouseservice.infrastructure.persistence.entity.ReceiptCalcConfigJpaEntity;
import com.aircargo.warehouseservice.infrastructure.persistence.repository.ReceiptCalcConfigJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA del puerto de configuración de cálculo. */
@Repository
public class ReceiptCalcConfigJpaAdapter implements ReceiptCalcConfigRepository {

    private final ReceiptCalcConfigJpaRepository jpaRepository;

    public ReceiptCalcConfigJpaAdapter(ReceiptCalcConfigJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static ReceiptCalcConfig toDomain(ReceiptCalcConfigJpaEntity entity) {
        if (entity == null) return null;
        ReceiptCalcConfig config = new ReceiptCalcConfig();
        BeanUtils.copyProperties(entity, config);
        return config;
    }

    private static ReceiptCalcConfigJpaEntity toEntity(ReceiptCalcConfig config) {
        if (config == null) return null;
        ReceiptCalcConfigJpaEntity entity = new ReceiptCalcConfigJpaEntity();
        BeanUtils.copyProperties(config, entity);
        return entity;
    }

    @Override
    @Transactional
    public ReceiptCalcConfig save(ReceiptCalcConfig config) {
        return toDomain(jpaRepository.save(toEntity(config)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReceiptCalcConfig> findTopByAirlineId(UUID airlineId) {
        return jpaRepository.findTopByAirlineId(airlineId).map(ReceiptCalcConfigJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReceiptCalcConfig> findTopByAirlineIdIsNull() {
        return jpaRepository.findTopByAirlineIdIsNull().map(ReceiptCalcConfigJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptCalcConfig> findAllByOrderByAirlineIdAscIdAsc() {
        return jpaRepository.findAllByOrderByAirlineIdAscIdAsc().stream()
                .map(ReceiptCalcConfigJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional
    public void deleteByAirlineId(UUID airlineId) {
        jpaRepository.deleteByAirlineId(airlineId);
    }
}

package com.aircargo.uldservice.infrastructure.persistence;

import com.aircargo.uldservice.domain.model.UldFlightOperator;
import com.aircargo.uldservice.domain.repository.UldFlightOperatorRepository;
import com.aircargo.uldservice.infrastructure.persistence.entity.UldFlightOperatorJpaEntity;
import com.aircargo.uldservice.infrastructure.persistence.repository.UldFlightOperatorJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA de la snapshot de operadores por (ULD, vuelo). */
@Repository
public class UldFlightOperatorJpaAdapter implements UldFlightOperatorRepository {

    private final UldFlightOperatorJpaRepository jpaRepository;

    public UldFlightOperatorJpaAdapter(UldFlightOperatorJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static UldFlightOperator toDomain(UldFlightOperatorJpaEntity entity) {
        if (entity == null) return null;
        UldFlightOperator operator = new UldFlightOperator();
        BeanUtils.copyProperties(entity, operator);
        return operator;
    }

    static UldFlightOperatorJpaEntity toEntity(UldFlightOperator operator) {
        if (operator == null) return null;
        UldFlightOperatorJpaEntity entity = new UldFlightOperatorJpaEntity();
        BeanUtils.copyProperties(operator, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UldFlightOperator> findByUldIdAndFlightId(UUID uldId, UUID flightId) {
        return jpaRepository.findByUldIdAndFlightId(uldId, flightId).map(UldFlightOperatorJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldFlightOperator> findByUldIdInAndFlightId(Collection<UUID> uldIds, UUID flightId) {
        return jpaRepository.findByUldIdInAndFlightId(uldIds, flightId).stream()
                .map(UldFlightOperatorJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional
    public UldFlightOperator save(UldFlightOperator operator) {
        return toDomain(jpaRepository.save(toEntity(operator)));
    }
}

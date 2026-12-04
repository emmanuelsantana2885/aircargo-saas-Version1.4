package com.aircargo.uldservice.infrastructure.persistence;

import com.aircargo.uldservice.domain.model.Uld;
import com.aircargo.uldservice.domain.model.UldStatus;
import com.aircargo.uldservice.domain.repository.UldRepository;
import com.aircargo.uldservice.infrastructure.persistence.entity.UldJpaEntity;
import com.aircargo.uldservice.infrastructure.persistence.repository.UldJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA del puerto de ULDs: traduce entre el modelo de dominio y el mapeo relacional. */
@Repository
public class UldJpaAdapter implements UldRepository {

    private final UldJpaRepository jpaRepository;

    public UldJpaAdapter(UldJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static Uld toDomain(UldJpaEntity entity) {
        if (entity == null) return null;
        Uld uld = new Uld();
        BeanUtils.copyProperties(entity, uld);
        return uld;
    }

    static UldJpaEntity toEntity(Uld uld) {
        if (uld == null) return null;
        UldJpaEntity entity = new UldJpaEntity();
        BeanUtils.copyProperties(uld, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Uld> findAll() {
        return jpaRepository.findAll().stream().map(UldJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Uld> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable).map(UldJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Uld> findById(UUID id) {
        return jpaRepository.findById(id).map(UldJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    @Transactional
    public Uld save(Uld uld) {
        return toDomain(jpaRepository.save(toEntity(uld)));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Uld> findByFlightId(UUID flightId) {
        return jpaRepository.findByFlightId(flightId).stream().map(UldJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Uld> findByFlightId(UUID flightId, Pageable pageable) {
        return jpaRepository.findByFlightId(flightId, pageable).map(UldJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Uld> findByAirlineId(UUID airlineId) {
        return jpaRepository.findByAirlineId(airlineId).stream().map(UldJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Uld> findByAirlineId(UUID airlineId, Pageable pageable) {
        return jpaRepository.findByAirlineId(airlineId, pageable).map(UldJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Uld> findByStatus(UldStatus status) {
        return jpaRepository.findByStatus(status).stream().map(UldJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Uld> findByUldNumber(String uldNumber) {
        return jpaRepository.findByUldNumber(uldNumber).map(UldJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Uld> findByDispatchedFlightId(UUID dispatchedFlightId) {
        return jpaRepository.findByDispatchedFlightId(dispatchedFlightId).stream()
                .map(UldJpaAdapter::toDomain).toList();
    }
}

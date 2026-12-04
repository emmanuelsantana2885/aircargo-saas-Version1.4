package com.aircargo.mawbservice.infrastructure.persistence;

import com.aircargo.mawbservice.domain.model.Mawb;
import com.aircargo.mawbservice.domain.model.MawbStatus;
import com.aircargo.mawbservice.domain.repository.MawbRepository;
import com.aircargo.mawbservice.infrastructure.persistence.entity.MawbJpaEntity;
import com.aircargo.mawbservice.infrastructure.persistence.repository.MawbJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MawbJpaAdapter implements MawbRepository {

    private final MawbJpaRepository jpaRepository;

    public MawbJpaAdapter(MawbJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static Mawb toDomain(MawbJpaEntity entity) {
        if (entity == null) return null;
        Mawb mawb = new Mawb();
        BeanUtils.copyProperties(entity, mawb);
        return mawb;
    }

    static MawbJpaEntity toEntity(Mawb mawb) {
        if (mawb == null) return null;
        MawbJpaEntity entity = new MawbJpaEntity();
        BeanUtils.copyProperties(mawb, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findAll() {
        return jpaRepository.findAll().stream().map(MawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findByAirlineId(UUID airlineId) {
        return jpaRepository.findByAirlineId(airlineId).stream().map(MawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findByFlightId(UUID flightId) {
        return jpaRepository.findByFlightId(flightId).stream().map(MawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findByStatus(MawbStatus status) {
        return jpaRepository.findByStatus(status).stream().map(MawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findByFlightIdAndStatus(UUID flightId, MawbStatus status) {
        return jpaRepository.findByFlightIdAndStatus(flightId, status).stream().map(MawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findByAirlineIdAndStatus(UUID airlineId, MawbStatus status) {
        return jpaRepository.findByAirlineIdAndStatus(airlineId, status).stream().map(MawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findByAirlineIdAndFlightId(UUID airlineId, UUID flightId) {
        return jpaRepository.findByAirlineIdAndFlightId(airlineId, flightId).stream().map(MawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findByAirlineIdAndFlightIdAndStatus(UUID airlineId, UUID flightId, MawbStatus status) {
        return jpaRepository.findByAirlineIdAndFlightIdAndStatus(airlineId, flightId, status).stream().map(MawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Mawb> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Mawb> findByAirlineId(UUID airlineId, Pageable pageable) {
        return jpaRepository.findByAirlineId(airlineId, pageable).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Mawb> findByFlightId(UUID flightId, Pageable pageable) {
        return jpaRepository.findByFlightId(flightId, pageable).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Mawb> findByStatus(MawbStatus status, Pageable pageable) {
        return jpaRepository.findByStatus(status, pageable).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Mawb> findByFlightIdAndStatus(UUID flightId, MawbStatus status, Pageable pageable) {
        return jpaRepository.findByFlightIdAndStatus(flightId, status, pageable).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Mawb> findByAirlineIdAndStatus(UUID airlineId, MawbStatus status, Pageable pageable) {
        return jpaRepository.findByAirlineIdAndStatus(airlineId, status, pageable).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Mawb> findByAirlineIdAndFlightId(UUID airlineId, UUID flightId, Pageable pageable) {
        return jpaRepository.findByAirlineIdAndFlightId(airlineId, flightId, pageable).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Mawb> findByAirlineIdAndFlightIdAndStatus(UUID airlineId, UUID flightId, MawbStatus status, Pageable pageable) {
        return jpaRepository.findByAirlineIdAndFlightIdAndStatus(airlineId, flightId, status, pageable).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Mawb> findById(UUID id) {
        return jpaRepository.findById(id).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Mawb> findByAwbNumber(String awbNumber) {
        return jpaRepository.findByAwbNumber(awbNumber).map(MawbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByAwbNumber(String awbNumber) {
        return jpaRepository.existsByAwbNumber(awbNumber);
    }

    @Override
    @Transactional
    public Mawb save(Mawb mawb) {
        return toDomain(jpaRepository.save(toEntity(mawb)));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }
}
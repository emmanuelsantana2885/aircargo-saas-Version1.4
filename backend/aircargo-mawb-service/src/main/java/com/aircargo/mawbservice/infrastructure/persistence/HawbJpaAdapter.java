package com.aircargo.mawbservice.infrastructure.persistence;

import com.aircargo.mawbservice.domain.model.Hawb;
import com.aircargo.mawbservice.domain.repository.HawbRepository;
import com.aircargo.mawbservice.infrastructure.persistence.entity.HawbJpaEntity;
import com.aircargo.mawbservice.infrastructure.persistence.repository.HawbJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class HawbJpaAdapter implements HawbRepository {

    private final HawbJpaRepository jpaRepository;

    public HawbJpaAdapter(HawbJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static Hawb toDomain(HawbJpaEntity entity) {
        if (entity == null) return null;
        Hawb hawb = new Hawb();
        BeanUtils.copyProperties(entity, hawb);
        return hawb;
    }

    static HawbJpaEntity toEntity(Hawb hawb) {
        if (hawb == null) return null;
        HawbJpaEntity entity = new HawbJpaEntity();
        BeanUtils.copyProperties(hawb, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Hawb> findByMawbId(UUID mawbId) {
        return jpaRepository.findByMawbId(mawbId).stream().map(HawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Hawb> findByAirlineId(UUID airlineId) {
        return jpaRepository.findByAirlineId(airlineId).stream().map(HawbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Hawb findByHawbNumber(String hawbNumber) {
        return toDomain(jpaRepository.findByHawbNumber(hawbNumber));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByHawbNumber(String hawbNumber) {
        return jpaRepository.existsByHawbNumber(hawbNumber);
    }

    @Override
    @Transactional
    public Hawb save(Hawb hawb) {
        return toDomain(jpaRepository.save(toEntity(hawb)));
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

    @Override
    @Transactional(readOnly = true)
    public Optional<Hawb> findById(UUID id) {
        return jpaRepository.findById(id).map(HawbJpaAdapter::toDomain);
    }
}
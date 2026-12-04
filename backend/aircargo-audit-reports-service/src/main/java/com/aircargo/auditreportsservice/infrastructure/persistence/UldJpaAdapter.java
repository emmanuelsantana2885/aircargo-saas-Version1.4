package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.Uld;
import com.aircargo.auditreportsservice.domain.repository.UldRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.UldJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.UldJpaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class UldJpaAdapter implements UldRepository {

    private final UldJpaRepository jpaRepository;

    public UldJpaAdapter(UldJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static Uld toDomain(UldJpaEntity entity) {
        if (entity == null) return null;
        Uld d = new Uld();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static UldJpaEntity toEntity(Uld d) {
        if (d == null) return null;
        UldJpaEntity e = new UldJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Uld> findAll() {
        return jpaRepository.findAll().stream().map(UldJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Uld> findByFlightId(UUID flightId) {
        return jpaRepository.findByFlightId(flightId).stream().map(UldJpaAdapter::toDomain).toList();
    }

}
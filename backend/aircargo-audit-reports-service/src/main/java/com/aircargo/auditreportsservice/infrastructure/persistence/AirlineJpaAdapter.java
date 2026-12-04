package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.Airline;
import com.aircargo.auditreportsservice.domain.repository.AirlineRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.AirlineJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.AirlineJpaRepository;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AirlineJpaAdapter implements AirlineRepository {

    private final AirlineJpaRepository jpaRepository;

    public AirlineJpaAdapter(AirlineJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static Airline toDomain(AirlineJpaEntity entity) {
        if (entity == null) return null;
        Airline d = new Airline();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static AirlineJpaEntity toEntity(Airline d) {
        if (d == null) return null;
        AirlineJpaEntity e = new AirlineJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Airline> findAll() {
        return jpaRepository.findAll().stream().map(AirlineJpaAdapter::toDomain).toList();
    }

}
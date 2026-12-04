package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.Flight;
import com.aircargo.auditreportsservice.domain.repository.FlightRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.FlightJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.FlightJpaRepository;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class FlightJpaAdapter implements FlightRepository {

    private final FlightJpaRepository jpaRepository;

    public FlightJpaAdapter(FlightJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static Flight toDomain(FlightJpaEntity entity) {
        if (entity == null) return null;
        Flight d = new Flight();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static FlightJpaEntity toEntity(Flight d) {
        if (d == null) return null;
        FlightJpaEntity e = new FlightJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flight> findAll() {
        return jpaRepository.findAll().stream().map(FlightJpaAdapter::toDomain).toList();
    }

}
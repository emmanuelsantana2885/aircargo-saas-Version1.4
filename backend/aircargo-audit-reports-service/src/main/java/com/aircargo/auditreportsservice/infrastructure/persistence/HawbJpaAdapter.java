package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.Hawb;
import com.aircargo.auditreportsservice.domain.repository.HawbRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.HawbJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.HawbJpaRepository;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class HawbJpaAdapter implements HawbRepository {

    private final HawbJpaRepository jpaRepository;

    public HawbJpaAdapter(HawbJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static Hawb toDomain(HawbJpaEntity entity) {
        if (entity == null) return null;
        Hawb d = new Hawb();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static HawbJpaEntity toEntity(Hawb d) {
        if (d == null) return null;
        HawbJpaEntity e = new HawbJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Hawb> findAll() {
        return jpaRepository.findAll().stream().map(HawbJpaAdapter::toDomain).toList();
    }

}
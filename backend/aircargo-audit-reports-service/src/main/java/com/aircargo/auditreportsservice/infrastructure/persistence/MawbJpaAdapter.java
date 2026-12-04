package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.Mawb;
import com.aircargo.auditreportsservice.domain.repository.MawbRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.MawbJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.MawbJpaRepository;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MawbJpaAdapter implements MawbRepository {

    private final MawbJpaRepository jpaRepository;

    public MawbJpaAdapter(MawbJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static Mawb toDomain(MawbJpaEntity entity) {
        if (entity == null) return null;
        Mawb d = new Mawb();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static MawbJpaEntity toEntity(Mawb d) {
        if (d == null) return null;
        MawbJpaEntity e = new MawbJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mawb> findAll() {
        return jpaRepository.findAll().stream().map(MawbJpaAdapter::toDomain).toList();
    }

}
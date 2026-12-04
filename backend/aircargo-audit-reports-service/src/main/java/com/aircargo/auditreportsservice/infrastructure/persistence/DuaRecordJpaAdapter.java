package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.DuaRecord;
import com.aircargo.auditreportsservice.domain.repository.DuaRecordRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.DuaRecordJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.DuaRecordJpaRepository;
import java.util.UUID;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class DuaRecordJpaAdapter implements DuaRecordRepository {

    private final DuaRecordJpaRepository jpaRepository;

    public DuaRecordJpaAdapter(DuaRecordJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static DuaRecord toDomain(DuaRecordJpaEntity entity) {
        if (entity == null) return null;
        DuaRecord d = new DuaRecord();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static DuaRecordJpaEntity toEntity(DuaRecord d) {
        if (d == null) return null;
        DuaRecordJpaEntity e = new DuaRecordJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByMawbId(UUID mawbId) {
        return jpaRepository.existsByMawbId(mawbId);
    }

}
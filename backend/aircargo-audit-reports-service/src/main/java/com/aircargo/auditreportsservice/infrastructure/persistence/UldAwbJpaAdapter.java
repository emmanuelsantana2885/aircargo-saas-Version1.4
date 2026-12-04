package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.UldAwb;
import com.aircargo.auditreportsservice.domain.repository.UldAwbRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.UldAwbJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.UldAwbJpaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class UldAwbJpaAdapter implements UldAwbRepository {

    private final UldAwbJpaRepository jpaRepository;

    public UldAwbJpaAdapter(UldAwbJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static UldAwb toDomain(UldAwbJpaEntity entity) {
        if (entity == null) return null;
        UldAwb d = new UldAwb();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static UldAwbJpaEntity toEntity(UldAwb d) {
        if (d == null) return null;
        UldAwbJpaEntity e = new UldAwbJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldAwb> findByMawbId(UUID mawbId) {
        return jpaRepository.findByMawbId(mawbId).stream().map(UldAwbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldAwb> findByUldId(UUID uldId) {
        return jpaRepository.findByUldId(uldId).stream().map(UldAwbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldAwb> findByUldIdIn(List<UUID> uldIds) {
        return jpaRepository.findByUldIdIn(uldIds).stream().map(UldAwbJpaAdapter::toDomain).toList();
    }

}
package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.AuditLog;
import com.aircargo.auditreportsservice.domain.repository.AuditLogRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.AuditLogJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.AuditLogJpaRepository;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AuditLogJpaAdapter implements AuditLogRepository {

    private final AuditLogJpaRepository jpaRepository;

    public AuditLogJpaAdapter(AuditLogJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static AuditLog toDomain(AuditLogJpaEntity entity) {
        if (entity == null) return null;
        AuditLog d = new AuditLog();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static AuditLogJpaEntity toEntity(AuditLog d) {
        if (d == null) return null;
        AuditLogJpaEntity e = new AuditLogJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional
    public AuditLog save(AuditLog auditLog) {
        return toDomain(jpaRepository.save(toEntity(auditLog)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByEntityTypeOrderByCreatedAtDesc(String entityType) {
        return jpaRepository.findByEntityTypeOrderByCreatedAtDesc(entityType).stream().map(AuditLogJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId) {
        return jpaRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId).stream().map(AuditLogJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findAll() {
        return jpaRepository.findAll().stream().map(AuditLogJpaAdapter::toDomain).toList();
    }

}
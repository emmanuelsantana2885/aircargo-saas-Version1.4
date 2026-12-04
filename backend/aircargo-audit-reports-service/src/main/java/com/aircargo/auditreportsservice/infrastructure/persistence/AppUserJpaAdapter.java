package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.AppUser;
import com.aircargo.auditreportsservice.domain.repository.AppUserRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.AppUserJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.AppUserJpaRepository;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AppUserJpaAdapter implements AppUserRepository {

    private final AppUserJpaRepository jpaRepository;

    public AppUserJpaAdapter(AppUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static AppUser toDomain(AppUserJpaEntity entity) {
        if (entity == null) return null;
        AppUser d = new AppUser();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static AppUserJpaEntity toEntity(AppUser d) {
        if (d == null) return null;
        AppUserJpaEntity e = new AppUserJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppUser> findAll() {
        return jpaRepository.findAll().stream().map(AppUserJpaAdapter::toDomain).toList();
    }

}
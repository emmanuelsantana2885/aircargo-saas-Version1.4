package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.infrastructure.persistence.entity.ViewPermissionJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.ViewPermissionJpaRepository;
import com.aircargo.authservice.domain.model.ViewPermission;
import com.aircargo.authservice.domain.repository.ViewPermissionRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link ViewPermissionRepository}: traduce entre el modelo de dominio
 * y la entidad de persistencia.
 */
@Component
public class ViewPermissionJpaAdapter implements ViewPermissionRepository {

    private final ViewPermissionJpaRepository repository;

    public ViewPermissionJpaAdapter(ViewPermissionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public ViewPermission save(ViewPermission permission) { return toDomain(repository.save(toEntity(permission))); }

    @Override
    public Optional<ViewPermission> findById(UUID id) { return repository.findById(id).map(ViewPermissionJpaAdapter::toDomain); }

    @Override
    public Optional<ViewPermission> findByViewName(String viewName) { return repository.findByCode(viewName).map(ViewPermissionJpaAdapter::toDomain); }

    @Override
    public List<ViewPermission> findAll() { return repository.findAllByOrderByCategoryAscCodeAsc().stream().map(ViewPermissionJpaAdapter::toDomain).toList(); }

    @Override
    public boolean existsByViewName(String viewName) { return repository.existsByCode(viewName); }

    @Override
    public void deleteById(UUID id) { repository.deleteById(id); }

    @Override
    public long count() { return repository.count(); }

    static ViewPermission toDomain(ViewPermissionJpaEntity entity) {
        if (entity == null) return null;
        ViewPermission domain = new ViewPermission();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static ViewPermissionJpaEntity toEntity(ViewPermission domain) {
        if (domain == null) return null;
        ViewPermissionJpaEntity entity = new ViewPermissionJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

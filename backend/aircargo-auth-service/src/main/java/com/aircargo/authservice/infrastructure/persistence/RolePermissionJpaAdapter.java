package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.domain.model.RolePermission;
import com.aircargo.authservice.domain.repository.RolePermissionRepository;
import com.aircargo.authservice.infrastructure.persistence.entity.RolePermissionJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.RolePermissionJpaRepository;
import com.aircargo.authservice.infrastructure.persistence.repository.ViewPermissionJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA del puerto {@link RolePermissionRepository}. */
@Component
public class RolePermissionJpaAdapter implements RolePermissionRepository {

    private final RolePermissionJpaRepository repository;
    private final ViewPermissionJpaRepository viewRepository;

    public RolePermissionJpaAdapter(RolePermissionJpaRepository repository,
                                    ViewPermissionJpaRepository viewRepository) {
        this.repository = repository;
        this.viewRepository = viewRepository;
    }

    @Override
    @Transactional
    public RolePermission save(RolePermission permission) {
        return toDomain(repository.save(toEntity(permission)));
    }

    @Override
    @Transactional
    public List<RolePermission> saveAll(List<RolePermission> permissions) {
        return repository.saveAll(permissions.stream().map(this::toEntity).toList())
            .stream().map(RolePermissionJpaAdapter::toDomain).toList();
    }

    @Override
    public Optional<RolePermission> findById(UUID id) {
        return repository.findById(id).map(RolePermissionJpaAdapter::toDomain);
    }

    @Override
    public List<RolePermission> findAll() {
        return repository.findAll().stream().map(RolePermissionJpaAdapter::toDomain).toList();
    }

    @Override
    public List<RolePermission> findByRole(String role) {
        return repository.findByRole(role).stream().map(RolePermissionJpaAdapter::toDomain).toList();
    }

    @Override
    public List<RolePermission> findByRoleAndCanAccessTrue(String role) {
        return repository.findByRoleAndCanAccessTrue(role).stream()
            .map(RolePermissionJpaAdapter::toDomain).toList();
    }

    @Override
    public Optional<RolePermission> findByRoleAndViewCode(String role, String viewCode) {
        return repository.findByRoleAndViewPermissionCode(role, viewCode)
            .map(RolePermissionJpaAdapter::toDomain);
    }

    @Override
    public boolean existsByRoleAndViewCodeAndCanAccessTrue(String role, String viewCode) {
        return repository.existsByRoleAndViewPermissionCodeAndCanAccessTrue(role, viewCode);
    }

    @Override
    public void deleteByRole(String role) {
        repository.deleteByRole(role);
    }

    @Override
    public long count() {
        return repository.count();
    }

    static RolePermission toDomain(RolePermissionJpaEntity entity) {
        if (entity == null) return null;
        RolePermission domain = new RolePermission();
        BeanUtils.copyProperties(entity, domain, "viewPermission");
        if (entity.getViewPermission() != null) {
            domain.setViewPermissionId(entity.getViewPermission().getId());
        }
        return domain;
    }

    RolePermissionJpaEntity toEntity(RolePermission domain) {
        if (domain == null) return null;
        RolePermissionJpaEntity entity = new RolePermissionJpaEntity();
        BeanUtils.copyProperties(domain, entity, "viewPermission", "viewPermissionId");
        if (domain.getViewPermissionId() != null) {
            entity.setViewPermission(viewRepository.getReferenceById(domain.getViewPermissionId()));
        }
        return entity;
    }
}

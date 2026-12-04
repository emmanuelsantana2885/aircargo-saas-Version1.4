package com.aircargo.uldservice.infrastructure.persistence;

import com.aircargo.uldservice.domain.model.UldTypeCatalog;
import com.aircargo.uldservice.domain.repository.UldTypeCatalogRepository;
import com.aircargo.uldservice.infrastructure.persistence.entity.UldTypeCatalogJpaEntity;
import com.aircargo.uldservice.infrastructure.persistence.repository.UldTypeCatalogJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA del catálogo de tipos ULD. */
@Repository
public class UldTypeCatalogJpaAdapter implements UldTypeCatalogRepository {

    private final UldTypeCatalogJpaRepository jpaRepository;

    public UldTypeCatalogJpaAdapter(UldTypeCatalogJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static UldTypeCatalog toDomain(UldTypeCatalogJpaEntity entity) {
        if (entity == null) return null;
        UldTypeCatalog type = new UldTypeCatalog();
        BeanUtils.copyProperties(entity, type);
        return type;
    }

    static UldTypeCatalogJpaEntity toEntity(UldTypeCatalog type) {
        if (type == null) return null;
        UldTypeCatalogJpaEntity entity = new UldTypeCatalogJpaEntity();
        BeanUtils.copyProperties(type, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldTypeCatalog> findAllOrdered() {
        return jpaRepository.findAllByOrderBySortOrderAscCodeAsc().stream()
                .map(UldTypeCatalogJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldTypeCatalog> findActiveOrdered() {
        return jpaRepository.findByIsActiveTrueOrderBySortOrderAscCodeAsc().stream()
                .map(UldTypeCatalogJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UldTypeCatalog> findById(UUID id) {
        return jpaRepository.findById(id).map(UldTypeCatalogJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UldTypeCatalog> findByCode(String code) {
        return jpaRepository.findByCodeIgnoreCase(code).map(UldTypeCatalogJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCode(String code) {
        return jpaRepository.existsByCodeIgnoreCase(code);
    }

    @Override
    @Transactional
    public UldTypeCatalog save(UldTypeCatalog type) {
        return toDomain(jpaRepository.save(toEntity(type)));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}

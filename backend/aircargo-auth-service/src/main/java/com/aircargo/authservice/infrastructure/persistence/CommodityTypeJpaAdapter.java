package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.infrastructure.persistence.entity.CommodityTypeJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.CommodityTypeJpaRepository;
import com.aircargo.authservice.domain.model.CommodityType;
import com.aircargo.authservice.domain.repository.CommodityTypeRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link CommodityTypeRepository}: traduce entre el modelo de dominio
 * y la entidad de persistencia.
 */
@Component
public class CommodityTypeJpaAdapter implements CommodityTypeRepository {

    private final CommodityTypeJpaRepository repository;

    public CommodityTypeJpaAdapter(CommodityTypeJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public CommodityType save(CommodityType type) { return toDomain(repository.save(toEntity(type))); }

    @Override
    public Optional<CommodityType> findById(UUID id) { return repository.findById(id).map(CommodityTypeJpaAdapter::toDomain); }

    @Override
    public Optional<CommodityType> findByCode(String code) { return repository.findByCodeIgnoreCase(code).map(CommodityTypeJpaAdapter::toDomain); }

    @Override
    public List<CommodityType> findAll() { return repository.findAllByOrderBySortOrderAscCodeAsc().stream().map(CommodityTypeJpaAdapter::toDomain).toList(); }

    @Override
    public boolean existsByCode(String code) { return repository.existsByCodeIgnoreCase(code); }

    @Override
    public void deleteById(UUID id) { repository.deleteById(id); }

    @Override
    public long count() { return repository.count(); }

    static CommodityType toDomain(CommodityTypeJpaEntity entity) {
        if (entity == null) return null;
        CommodityType domain = new CommodityType();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static CommodityTypeJpaEntity toEntity(CommodityType domain) {
        if (domain == null) return null;
        CommodityTypeJpaEntity entity = new CommodityTypeJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

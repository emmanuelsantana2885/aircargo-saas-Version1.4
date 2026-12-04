package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.infrastructure.persistence.entity.SiteJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.SiteJpaRepository;
import com.aircargo.authservice.domain.model.Site;
import com.aircargo.authservice.domain.repository.SiteRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link SiteRepository}: traduce entre el modelo de dominio
 * y la entidad de persistencia.
 */
@Component
public class SiteJpaAdapter implements SiteRepository {

    private final SiteJpaRepository repository;

    public SiteJpaAdapter(SiteJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Site save(Site site) { return toDomain(repository.save(toEntity(site))); }

    @Override
    public Optional<Site> findById(UUID id) { return repository.findById(id).map(SiteJpaAdapter::toDomain); }

    @Override
    public Optional<Site> findByCode(String code) { return repository.findByCode(code).map(SiteJpaAdapter::toDomain); }

    @Override
    public List<Site> findAll() { return repository.findAll().stream().map(SiteJpaAdapter::toDomain).toList(); }

    @Override
    public List<Site> findAllActive() { return repository.findByIsActiveTrue().stream().map(SiteJpaAdapter::toDomain).toList(); }

    @Override
    public boolean existsByCode(String code) { return repository.existsByCode(code); }

    @Override
    public void deleteById(UUID id) { repository.deleteById(id); }

    @Override
    public long count() { return repository.count(); }

    static Site toDomain(SiteJpaEntity entity) {
        if (entity == null) return null;
        Site domain = new Site();
        BeanUtils.copyProperties(entity, domain);
        return domain;
    }

    static SiteJpaEntity toEntity(Site domain) {
        if (domain == null) return null;
        SiteJpaEntity entity = new SiteJpaEntity();
        BeanUtils.copyProperties(domain, entity);
        return entity;
    }
}

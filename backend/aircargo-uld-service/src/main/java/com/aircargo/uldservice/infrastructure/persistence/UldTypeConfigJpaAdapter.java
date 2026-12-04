package com.aircargo.uldservice.infrastructure.persistence;

import com.aircargo.uldservice.domain.model.UldTypeConfig;
import com.aircargo.uldservice.domain.repository.UldTypeConfigRepository;
import com.aircargo.uldservice.infrastructure.persistence.entity.UldTypeConfigJpaEntity;
import com.aircargo.uldservice.infrastructure.persistence.repository.UldTypeConfigJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA de la configuración de tara por tipo ULD y aerolínea. */
@Repository
public class UldTypeConfigJpaAdapter implements UldTypeConfigRepository {

    private final UldTypeConfigJpaRepository jpaRepository;

    public UldTypeConfigJpaAdapter(UldTypeConfigJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static UldTypeConfig toDomain(UldTypeConfigJpaEntity entity) {
        if (entity == null) return null;
        UldTypeConfig config = new UldTypeConfig();
        BeanUtils.copyProperties(entity, config);
        return config;
    }

    static UldTypeConfigJpaEntity toEntity(UldTypeConfig config) {
        if (config == null) return null;
        UldTypeConfigJpaEntity entity = new UldTypeConfigJpaEntity();
        BeanUtils.copyProperties(config, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldTypeConfig> findAll() {
        return jpaRepository.findAll().stream().map(UldTypeConfigJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldTypeConfig> findByAirlineId(UUID airlineId) {
        return jpaRepository.findByAirlineId(airlineId).stream()
                .map(UldTypeConfigJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UldTypeConfig> findById(UUID id) {
        return jpaRepository.findById(id).map(UldTypeConfigJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    @Transactional
    public UldTypeConfig save(UldTypeConfig config) {
        return toDomain(jpaRepository.save(toEntity(config)));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void deleteByAirlineId(UUID airlineId) {
        jpaRepository.deleteByAirlineId(airlineId);
    }
}

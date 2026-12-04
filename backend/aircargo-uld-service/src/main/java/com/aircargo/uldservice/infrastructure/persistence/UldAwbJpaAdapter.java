package com.aircargo.uldservice.infrastructure.persistence;

import com.aircargo.uldservice.domain.model.UldAwb;
import com.aircargo.uldservice.domain.repository.UldAwbRepository;
import com.aircargo.uldservice.infrastructure.persistence.entity.UldAwbJpaEntity;
import com.aircargo.uldservice.infrastructure.persistence.repository.UldAwbJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA de los enlaces ULD ↔ MAWB. */
@Repository
public class UldAwbJpaAdapter implements UldAwbRepository {

    private final UldAwbJpaRepository jpaRepository;

    public UldAwbJpaAdapter(UldAwbJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static UldAwb toDomain(UldAwbJpaEntity entity) {
        if (entity == null) return null;
        UldAwb link = new UldAwb();
        BeanUtils.copyProperties(entity, link);
        return link;
    }

    static UldAwbJpaEntity toEntity(UldAwb link) {
        if (link == null) return null;
        UldAwbJpaEntity entity = new UldAwbJpaEntity();
        BeanUtils.copyProperties(link, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldAwb> findAll() {
        return jpaRepository.findAll().stream().map(UldAwbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UldAwb> findById(UUID id) {
        return jpaRepository.findById(id).map(UldAwbJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    @Transactional
    public UldAwb save(UldAwb link) {
        return toDomain(jpaRepository.save(toEntity(link)));
    }

    @Override
    @Transactional
    public List<UldAwb> saveAll(List<UldAwb> links) {
        List<UldAwbJpaEntity> entities = links.stream().map(UldAwbJpaAdapter::toEntity).toList();
        return jpaRepository.saveAll(entities).stream().map(UldAwbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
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

    @Override
    @Transactional(readOnly = true)
    public List<UldAwb> findByMawbId(UUID mawbId) {
        return jpaRepository.findByMawbId(mawbId).stream().map(UldAwbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UldAwb> findByMawbLabel(String mawbLabel) {
        return jpaRepository.findByMawbLabel(mawbLabel).stream().map(UldAwbJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UldAwb> findByUldIdAndMawbId(UUID uldId, UUID mawbId) {
        return jpaRepository.findByUldIdAndMawbId(uldId, mawbId).map(UldAwbJpaAdapter::toDomain);
    }
}

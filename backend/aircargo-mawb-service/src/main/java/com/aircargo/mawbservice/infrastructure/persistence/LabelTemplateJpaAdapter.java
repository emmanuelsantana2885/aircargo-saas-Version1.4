package com.aircargo.mawbservice.infrastructure.persistence;

import com.aircargo.mawbservice.domain.model.LabelTemplate;
import com.aircargo.mawbservice.domain.model.LabelType;
import com.aircargo.mawbservice.domain.repository.LabelTemplateRepository;
import com.aircargo.mawbservice.infrastructure.persistence.entity.LabelTemplateJpaEntity;
import com.aircargo.mawbservice.infrastructure.persistence.repository.LabelTemplateJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class LabelTemplateJpaAdapter implements LabelTemplateRepository {

    private final LabelTemplateJpaRepository jpaRepository;

    public LabelTemplateJpaAdapter(LabelTemplateJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static LabelTemplate toDomain(LabelTemplateJpaEntity entity) {
        if (entity == null) return null;
        LabelTemplate template = new LabelTemplate();
        BeanUtils.copyProperties(entity, template);
        return template;
    }

    static LabelTemplateJpaEntity toEntity(LabelTemplate template) {
        if (template == null) return null;
        LabelTemplateJpaEntity entity = new LabelTemplateJpaEntity();
        BeanUtils.copyProperties(template, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LabelTemplate> findAllByTypeOrderByUpdatedAtDesc(LabelType type) {
        return jpaRepository.findAllByTypeOrderByUpdatedAtDesc(type).stream().map(LabelTemplateJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LabelTemplate> findFirstByTypeAndIsDefaultTrue(LabelType type) {
        return jpaRepository.findFirstByTypeAndIsDefaultTrue(type).map(LabelTemplateJpaAdapter::toDomain);
    }

    @Override
    @Transactional
    public LabelTemplate save(LabelTemplate labelTemplate) {
        return toDomain(jpaRepository.save(toEntity(labelTemplate)));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LabelTemplate> findById(UUID id) {
        return jpaRepository.findById(id).map(LabelTemplateJpaAdapter::toDomain);
    }
}
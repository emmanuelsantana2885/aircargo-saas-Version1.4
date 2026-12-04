package com.aircargo.mawbservice.domain.repository;

import com.aircargo.mawbservice.domain.model.LabelTemplate;
import com.aircargo.mawbservice.domain.model.LabelType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LabelTemplateRepository {
    List<LabelTemplate> findAllByTypeOrderByUpdatedAtDesc(LabelType type);
    Optional<LabelTemplate> findFirstByTypeAndIsDefaultTrue(LabelType type);

    LabelTemplate save(LabelTemplate labelTemplate);
    void deleteById(UUID id);
    boolean existsById(UUID id);
    Optional<LabelTemplate> findById(UUID id);
}
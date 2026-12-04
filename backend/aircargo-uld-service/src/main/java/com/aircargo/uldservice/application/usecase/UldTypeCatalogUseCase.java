package com.aircargo.uldservice.application.usecase;

import com.aircargo.uldservice.application.dto.UldTypeCatalogDTO;
import com.aircargo.uldservice.domain.model.UldTypeCatalog;
import com.aircargo.uldservice.domain.repository.UldTypeCatalogRepository;
import com.aircargo.uldservice.domain.model.UldTypes;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UldTypeCatalogUseCase {

    private final UldTypeCatalogRepository repository;

    public UldTypeCatalogUseCase(UldTypeCatalogRepository repository) {
        this.repository = repository;
    }

    @Cacheable(value = "uld-type-catalog", key = "#activeOnly != null && #activeOnly ? 'active' : 'all'")
    public List<UldTypeCatalogDTO> getAll(Boolean activeOnly) {
        List<UldTypeCatalog> items = Boolean.TRUE.equals(activeOnly)
                ? repository.findActiveOrdered()
                : repository.findAllOrdered();
        return items.stream().map(UldTypeCatalogDTO::fromEntity).toList();
    }

    public Optional<UldTypeCatalogDTO> getById(UUID id) {
        return repository.findById(id).map(UldTypeCatalogDTO::fromEntity);
    }

    @Transactional
    @CacheEvict(value = "uld-type-catalog", allEntries = true)
    public UldTypeCatalogDTO create(UldTypeCatalogDTO dto) {
        String code = UldTypes.normalize(dto.getCode());
        if (!UldTypes.isValid(code)) {
            throw new IllegalArgumentException("Código de tipo ULD inválido: use 3-5 caracteres alfanuméricos (ej. PMC, AKE)");
        }
        if (repository.existsByCode(code)) {
            throw new IllegalArgumentException("El tipo ULD " + code + " ya existe en el catálogo");
        }
        dto.setCode(code);
        if (dto.getSortOrder() == null) dto.setSortOrder(100);
        return UldTypeCatalogDTO.fromEntity(repository.save(UldTypeCatalogDTO.toEntity(dto)));
    }

    @Transactional
    @CacheEvict(value = "uld-type-catalog", allEntries = true)
    public Optional<UldTypeCatalogDTO> update(UUID id, UldTypeCatalogDTO dto) {
        return repository.findById(id).map(existing -> {
            if (dto.getCode() != null) {
                String code = UldTypes.normalize(dto.getCode());
                if (!UldTypes.isValid(code)) {
                    throw new IllegalArgumentException("Código de tipo ULD inválido: use 3-5 caracteres alfanuméricos");
                }
                repository.findByCode(code)
                        .filter(other -> !other.getId().equals(id))
                        .ifPresent(other -> { throw new IllegalArgumentException("El tipo ULD " + code + " ya existe en el catálogo"); });
                existing.setCode(code);
            }
            if (dto.getDescription() != null) existing.setDescription(dto.getDescription());
            if (dto.getIsActive() != null) existing.setIsActive(dto.getIsActive());
            if (dto.getSortOrder() != null) existing.setSortOrder(dto.getSortOrder());
            return UldTypeCatalogDTO.fromEntity(repository.save(existing));
        });
    }

    @Transactional
    @CacheEvict(value = "uld-type-catalog", allEntries = true)
    public boolean delete(UUID id) {
        if (!repository.existsById(id)) return false;
        repository.deleteById(id);
        return true;
    }
}

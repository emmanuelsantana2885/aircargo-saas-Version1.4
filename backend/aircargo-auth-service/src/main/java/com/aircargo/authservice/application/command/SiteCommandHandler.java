package com.aircargo.authservice.application.command;

import com.aircargo.authservice.application.dto.SiteDTO;
import com.aircargo.authservice.domain.model.Site;
import com.aircargo.authservice.domain.repository.SiteRepository;
import org.springframework.cache.annotation.CacheEvict;

import java.util.Optional;
import java.util.UUID;

/**
 * Command handler for site writes (CQRS write side).
 */
public class SiteCommandHandler {

    private final SiteRepository repository;

    public SiteCommandHandler(SiteRepository repository) {
        this.repository = repository;
    }

    @CacheEvict(value = "sites", allEntries = true)
    public SiteDTO create(SiteDTO dto) {
        Site entity = SiteDTO.toEntity(dto);
        Site saved = repository.save(entity);
        return SiteDTO.fromEntity(saved);
    }

    @CacheEvict(value = "sites", allEntries = true)
    public Optional<SiteDTO> update(UUID id, SiteDTO dto) {
        return repository.findById(id)
                .map(existing -> {
                    existing.setCode(dto.getCode());
                    existing.setName(dto.getName());
                    existing.setCountry(dto.getCountry());
                    existing.setIsActive(dto.getIsActive());
                    return repository.save(existing);
                })
                .map(SiteDTO::fromEntity);
    }

    @CacheEvict(value = "sites", allEntries = true)
    public boolean delete(UUID id) {
        if (repository.findById(id).isEmpty()) return false;
        repository.deleteById(id);
        return true;
    }
}
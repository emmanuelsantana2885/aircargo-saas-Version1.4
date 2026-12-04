package com.aircargo.authservice.application.query;

import com.aircargo.authservice.application.dto.SiteDTO;
import com.aircargo.authservice.domain.repository.SiteRepository;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Lado QUERY de sitios (paso 2.1 CQRS): lecturas cacheadas, sin mutaciones.
 * Las escrituras viven en {@code application.command.SiteCommandHandler}.
 */
public class SiteQueryService {

    private final SiteRepository repository;

    public SiteQueryService(SiteRepository repository) {
        this.repository = repository;
    }

    @Cacheable(value = "sites", key = "'all'")
    public List<SiteDTO> getAll() {
        return repository.findAll().stream().map(SiteDTO::fromEntity).toList();
    }

    @Cacheable(value = "sites", key = "'active'")
    public List<SiteDTO> getActive() {
        return repository.findAllActive().stream().map(SiteDTO::fromEntity).toList();
    }

    @Cacheable(value = "sites", key = "#id")
    public Optional<SiteDTO> getById(UUID id) {
        return repository.findById(id).map(SiteDTO::fromEntity);
    }
}

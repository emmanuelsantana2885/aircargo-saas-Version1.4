package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.Site;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de repositorio para Site.
 * Define el contrato de persistencia que el dominio necesita.
 * La implementación concreta vive en infrastructure/persistence.
 */
public interface SiteRepository {

    Site save(Site site);

    Optional<Site> findById(UUID id);

    Optional<Site> findByCode(String code);

    List<Site> findAll();

    List<Site> findAllActive();

    boolean existsByCode(String code);

    void deleteById(UUID id);

    long count();
}

package com.aircargo.uldservice.domain.repository;

import com.aircargo.uldservice.domain.model.UldTypeCatalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia del catálogo de tipos ULD (normas IATA). */
public interface UldTypeCatalogRepository {

    List<UldTypeCatalog> findAllOrdered();

    List<UldTypeCatalog> findActiveOrdered();

    Optional<UldTypeCatalog> findById(UUID id);

    Optional<UldTypeCatalog> findByCode(String code);

    boolean existsById(UUID id);

    boolean existsByCode(String code);

    UldTypeCatalog save(UldTypeCatalog type);

    void deleteById(UUID id);
}

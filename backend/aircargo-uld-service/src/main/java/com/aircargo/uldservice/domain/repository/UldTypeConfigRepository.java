package com.aircargo.uldservice.domain.repository;

import com.aircargo.uldservice.domain.model.UldTypeConfig;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de la configuración de tara por tipo ULD y aerolínea. */
public interface UldTypeConfigRepository {

    List<UldTypeConfig> findAll();

    List<UldTypeConfig> findByAirlineId(UUID airlineId);

    Optional<UldTypeConfig> findById(UUID id);

    boolean existsById(UUID id);

    UldTypeConfig save(UldTypeConfig config);

    void deleteById(UUID id);

    void deleteByAirlineId(UUID airlineId);
}

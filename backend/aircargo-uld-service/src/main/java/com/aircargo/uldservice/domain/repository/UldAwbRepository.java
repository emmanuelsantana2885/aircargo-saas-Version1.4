package com.aircargo.uldservice.domain.repository;

import com.aircargo.uldservice.domain.model.UldAwb;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de los enlaces ULD ↔ MAWB. */
public interface UldAwbRepository {

    List<UldAwb> findAll();

    Optional<UldAwb> findById(UUID id);

    boolean existsById(UUID id);

    UldAwb save(UldAwb link);

    List<UldAwb> saveAll(List<UldAwb> links);

    void deleteById(UUID id);

    List<UldAwb> findByUldId(UUID uldId);

    List<UldAwb> findByUldIdIn(List<UUID> uldIds);

    List<UldAwb> findByMawbId(UUID mawbId);

    List<UldAwb> findByMawbLabel(String mawbLabel);

    Optional<UldAwb> findByUldIdAndMawbId(UUID uldId, UUID mawbId);
}

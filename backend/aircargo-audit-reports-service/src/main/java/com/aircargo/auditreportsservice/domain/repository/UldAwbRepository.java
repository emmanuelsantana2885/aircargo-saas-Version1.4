package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.UldAwb;

import java.util.List;
import java.util.UUID;

/** Puerto de persistencia de enlaces ULD-AWB. */
public interface UldAwbRepository {
    List<UldAwb> findByMawbId(UUID mawbId);

    List<UldAwb> findByUldId(UUID uldId);

    List<UldAwb> findByUldIdIn(List<UUID> uldIds);
}

package com.aircargo.mawbservice.service;

import com.aircargo.common.dto.PageResponse;
import com.aircargo.mawbservice.dto.MawbDTO;
import com.aircargo.mawbservice.entity.MawbStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface MawbService {
    List<MawbDTO> getAll(UUID airlineId, UUID flightId, MawbStatus status);
    PageResponse<MawbDTO> getAll(UUID airlineId, UUID flightId, MawbStatus status, int page, int size);
    Optional<MawbDTO> getById(UUID id);
    Optional<MawbDTO> getByAwbNumber(String awbNumber);
    List<MawbDTO> getByFlightId(UUID flightId);
    MawbDTO create(MawbDTO dto);
    Optional<MawbDTO> update(UUID id, MawbDTO dto);
    Optional<MawbDTO> updateStatus(UUID id, MawbStatus status);
    /**
     * Replaces the MAWB supporting documents. {@code docs} may be the JSON array
     * sent by the UI, an object with a {@code docs} array, or a single document
     * object; it is always persisted as a JSON array.
     */
    void updateSupportingDocs(UUID id, Object docs);
    byte[] getSupportingDocsPdf(UUID id);
    boolean delete(UUID id);
}

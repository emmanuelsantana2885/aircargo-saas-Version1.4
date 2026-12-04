package com.aircargo.mawbservice.domain.repository;

import com.aircargo.mawbservice.domain.model.Hawb;

import java.util.List;
import java.util.UUID;

public interface HawbRepository {
    List<Hawb> findByMawbId(UUID mawbId);
    List<Hawb> findByAirlineId(UUID airlineId);
    Hawb findByHawbNumber(String hawbNumber);
    boolean existsByHawbNumber(String hawbNumber);

    Hawb save(Hawb hawb);
    void deleteById(UUID id);
    boolean existsById(UUID id);
    java.util.Optional<Hawb> findById(UUID id);
}
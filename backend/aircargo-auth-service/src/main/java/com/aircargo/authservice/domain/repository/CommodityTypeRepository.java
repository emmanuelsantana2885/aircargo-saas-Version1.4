package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.CommodityType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommodityTypeRepository {
    CommodityType save(CommodityType type);
    Optional<CommodityType> findById(UUID id);
    Optional<CommodityType> findByCode(String code);
    List<CommodityType> findAll();
    boolean existsByCode(String code);
    void deleteById(UUID id);
    long count();
}

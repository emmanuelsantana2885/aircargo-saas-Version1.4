package com.aircargo.authservice.application.query;

import com.aircargo.authservice.application.dto.CommodityTypeDTO;
import com.aircargo.authservice.domain.model.CommodityType;
import com.aircargo.authservice.domain.repository.CommodityTypeRepository;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Lado QUERY de commodity types (paso 2 CQRS): lecturas, sin mutaciones.
 */
public class CommodityTypeQueryService {

    private final CommodityTypeRepository repository;

    public CommodityTypeQueryService(CommodityTypeRepository repository) {
        this.repository = repository;
    }

    public List<CommodityTypeDTO> getAll(boolean activeOnly) {
        return repository.findAll().stream()
            .filter(c -> !activeOnly || Boolean.TRUE.equals(c.getIsActive()))
            .sorted(Comparator
                .comparing((CommodityType c) -> c.getSortOrder() != null ? c.getSortOrder() : 0)
                .thenComparing(c -> c.getCode() != null ? c.getCode() : ""))
            .map(CommodityTypeDTO::fromEntity)
            .toList();
    }

    public CommodityTypeDTO getById(UUID id) {
        CommodityType entity = repository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Commodity type not found: " + id));
        return CommodityTypeDTO.fromEntity(entity);
    }

    public CommodityTypeDTO getByCode(String code) {
        CommodityType entity = repository.findByCode(code)
            .orElseThrow(() -> new IllegalArgumentException("Commodity type not found: " + code));
        return CommodityTypeDTO.fromEntity(entity);
    }
}
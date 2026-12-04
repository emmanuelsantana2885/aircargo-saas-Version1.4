package com.aircargo.authservice.application.dto;

import com.aircargo.authservice.domain.model.CommodityType;

import java.util.UUID;

public record CommodityTypeDTO(
    UUID id,
    String code,
    String label,
    String description,
    String color,
    Integer sortOrder,
    Boolean isActive
) {
    public static CommodityTypeDTO fromEntity(CommodityType entity) {
        return new CommodityTypeDTO(
            entity.getId(),
            entity.getCode(),
            entity.getLabel(),
            entity.getDescription(),
            entity.getColor(),
            entity.getSortOrder(),
            entity.getIsActive()
        );
    }
}

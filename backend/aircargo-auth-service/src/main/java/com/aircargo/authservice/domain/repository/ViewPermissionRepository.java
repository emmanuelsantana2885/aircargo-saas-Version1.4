package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.ViewPermission;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ViewPermissionRepository {
    ViewPermission save(ViewPermission permission);
    Optional<ViewPermission> findById(UUID id);
    Optional<ViewPermission> findByViewName(String viewName);
    List<ViewPermission> findAll();
    boolean existsByViewName(String viewName);
    void deleteById(UUID id);
    long count();
}

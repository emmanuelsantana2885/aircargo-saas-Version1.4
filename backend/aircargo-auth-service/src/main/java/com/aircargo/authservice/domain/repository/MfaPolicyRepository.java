package com.aircargo.authservice.domain.repository;

import com.aircargo.authservice.domain.model.MfaPolicy;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MfaPolicyRepository {
    MfaPolicy save(MfaPolicy policy);
    Optional<MfaPolicy> findById(Integer id);
    Optional<MfaPolicy> findSingleton();
    List<MfaPolicy> findAll();
    void deleteById(Integer id);
}

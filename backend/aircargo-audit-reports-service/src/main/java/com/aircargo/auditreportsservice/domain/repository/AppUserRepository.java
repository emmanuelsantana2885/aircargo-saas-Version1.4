package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.AppUser;

import java.util.List;

/** Puerto de persistencia de usuarios. */
public interface AppUserRepository {
    List<AppUser> findAll();
}

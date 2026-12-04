package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.Mawb;

import java.util.List;

/** Puerto de persistencia de MAWBs. */
public interface MawbRepository {
    List<Mawb> findAll();
}

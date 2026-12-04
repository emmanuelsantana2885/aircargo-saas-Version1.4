package com.aircargo.auditreportsservice.domain.repository;

import com.aircargo.auditreportsservice.domain.model.Hawb;

import java.util.List;

/** Puerto de persistencia de HAWBs. */
public interface HawbRepository {
    List<Hawb> findAll();
}

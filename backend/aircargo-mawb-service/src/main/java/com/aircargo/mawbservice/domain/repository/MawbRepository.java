package com.aircargo.mawbservice.domain.repository;

import com.aircargo.mawbservice.domain.model.Mawb;
import com.aircargo.mawbservice.domain.model.MawbStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MawbRepository {
    List<Mawb> findAll();
    List<Mawb> findByAirlineId(UUID airlineId);
    List<Mawb> findByFlightId(UUID flightId);
    List<Mawb> findByStatus(MawbStatus status);
    List<Mawb> findByFlightIdAndStatus(UUID flightId, MawbStatus status);
    List<Mawb> findByAirlineIdAndStatus(UUID airlineId, MawbStatus status);
    List<Mawb> findByAirlineIdAndFlightId(UUID airlineId, UUID flightId);
    List<Mawb> findByAirlineIdAndFlightIdAndStatus(UUID airlineId, UUID flightId, MawbStatus status);

    org.springframework.data.domain.Page<Mawb> findAll(org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<Mawb> findByAirlineId(UUID airlineId, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<Mawb> findByFlightId(UUID flightId, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<Mawb> findByStatus(MawbStatus status, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<Mawb> findByFlightIdAndStatus(UUID flightId, MawbStatus status, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<Mawb> findByAirlineIdAndStatus(UUID airlineId, MawbStatus status, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<Mawb> findByAirlineIdAndFlightId(UUID airlineId, UUID flightId, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<Mawb> findByAirlineIdAndFlightIdAndStatus(UUID airlineId, UUID flightId, MawbStatus status, org.springframework.data.domain.Pageable pageable);

    Optional<Mawb> findById(UUID id);
    Optional<Mawb> findByAwbNumber(String awbNumber);
    boolean existsByAwbNumber(String awbNumber);

    Mawb save(Mawb mawb);
    void deleteById(UUID id);
    boolean existsById(UUID id);
}
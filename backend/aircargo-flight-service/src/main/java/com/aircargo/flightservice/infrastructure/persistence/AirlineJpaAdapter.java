package com.aircargo.flightservice.infrastructure.persistence;

import com.aircargo.flightservice.application.dto.AirlineDTO;
import com.aircargo.flightservice.domain.model.Airline;
import com.aircargo.flightservice.domain.repository.AirlineRepository;
import com.aircargo.flightservice.infrastructure.persistence.entity.AirlineJpaEntity;
import com.aircargo.flightservice.infrastructure.persistence.repository.AirlineJpaRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class AirlineJpaAdapter implements AirlineRepository {

    private final AirlineJpaRepository jpaRepository;

    public AirlineJpaAdapter(AirlineJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    @CacheEvict(value = "airlines", allEntries = true)
    public Airline save(Airline airline) {
        AirlineJpaEntity entity = toEntity(airline);
        AirlineJpaEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "airlines", key = "#id")
    public Optional<Airline> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Airline> findByCode(String code) {
        return jpaRepository.findByCode(code).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "airlines")
    public List<Airline> findAll() {
        return jpaRepository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCode(String code) {
        return jpaRepository.existsByCode(code);
    }

    @Override
    @Transactional
    @CacheEvict(value = "airlines", allEntries = true)
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return jpaRepository.count();
    }

    private AirlineJpaEntity toEntity(Airline airline) {
        AirlineJpaEntity entity = new AirlineJpaEntity();
        entity.setId(airline.getId());
        entity.setCode(airline.getCode());
        entity.setName(airline.getName());
        entity.setIataCode(airline.getIataCode());
        entity.setCountry(airline.getCountry());
        entity.setIsActive(airline.getIsActive());
        entity.setCreatedAt(airline.getCreatedAt());
        entity.setUpdatedAt(airline.getUpdatedAt());
        return entity;
    }

    private Airline toDomain(AirlineJpaEntity entity) {
        Airline airline = new Airline();
        airline.setId(entity.getId());
        airline.setCode(entity.getCode());
        airline.setName(entity.getName());
        airline.setIataCode(entity.getIataCode());
        airline.setCountry(entity.getCountry());
        airline.setIsActive(entity.getIsActive());
        airline.setCreatedAt(entity.getCreatedAt());
        airline.setUpdatedAt(entity.getUpdatedAt());
        return airline;
    }
}

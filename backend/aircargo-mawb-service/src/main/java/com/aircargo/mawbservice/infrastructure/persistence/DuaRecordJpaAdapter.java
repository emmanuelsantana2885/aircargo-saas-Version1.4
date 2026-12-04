package com.aircargo.mawbservice.infrastructure.persistence;

import com.aircargo.mawbservice.domain.model.DuaRecord;
import com.aircargo.mawbservice.domain.repository.DuaRecordRepository;
import com.aircargo.mawbservice.infrastructure.persistence.entity.DuaRecordJpaEntity;
import com.aircargo.mawbservice.infrastructure.persistence.repository.DuaRecordJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class DuaRecordJpaAdapter implements DuaRecordRepository {

    private final DuaRecordJpaRepository jpaRepository;

    public DuaRecordJpaAdapter(DuaRecordJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    static DuaRecord toDomain(DuaRecordJpaEntity entity) {
        if (entity == null) return null;
        DuaRecord dua = new DuaRecord();
        BeanUtils.copyProperties(entity, dua);
        return dua;
    }

    static DuaRecordJpaEntity toEntity(DuaRecord dua) {
        if (dua == null) return null;
        DuaRecordJpaEntity entity = new DuaRecordJpaEntity();
        BeanUtils.copyProperties(dua, entity);
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DuaRecord> findAllByOrderByCreatedAtDesc() {
        return jpaRepository.findAllByOrderByCreatedAtDesc().stream().map(DuaRecordJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DuaRecord> findByMawbIdOrderByCreatedAtDesc(UUID mawbId) {
        return jpaRepository.findByMawbIdOrderByCreatedAtDesc(mawbId).stream().map(DuaRecordJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DuaRecord> findByMawbIdAndDuaNumber(UUID mawbId, String duaNumber) {
        return jpaRepository.findByMawbIdAndDuaNumber(mawbId, duaNumber).map(DuaRecordJpaAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByMawbId(UUID mawbId) {
        return jpaRepository.existsByMawbId(mawbId);
    }

    @Override
    @Transactional
    public DuaRecord save(DuaRecord duaRecord) {
        return toDomain(jpaRepository.save(toEntity(duaRecord)));
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DuaRecord> findById(UUID id) {
        return jpaRepository.findById(id).map(DuaRecordJpaAdapter::toDomain);
    }
}
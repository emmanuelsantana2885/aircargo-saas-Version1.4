package com.aircargo.auditreportsservice.infrastructure.persistence;


import com.aircargo.auditreportsservice.domain.model.Booking;
import com.aircargo.auditreportsservice.domain.repository.BookingRepository;
import com.aircargo.auditreportsservice.infrastructure.persistence.entity.BookingJpaEntity;
import com.aircargo.auditreportsservice.infrastructure.persistence.repository.BookingJpaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class BookingJpaAdapter implements BookingRepository {

    private final BookingJpaRepository jpaRepository;

    public BookingJpaAdapter(BookingJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    private static Booking toDomain(BookingJpaEntity entity) {
        if (entity == null) return null;
        Booking d = new Booking();
        BeanUtils.copyProperties(entity, d);
        return d;
    }

    private static BookingJpaEntity toEntity(Booking d) {
        if (d == null) return null;
        BookingJpaEntity e = new BookingJpaEntity();
        BeanUtils.copyProperties(d, e);
        return e;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findAll() {
        return jpaRepository.findAll().stream().map(BookingJpaAdapter::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findByFlightId(UUID flightId) {
        return jpaRepository.findByFlightId(flightId).stream().map(BookingJpaAdapter::toDomain).toList();
    }

}
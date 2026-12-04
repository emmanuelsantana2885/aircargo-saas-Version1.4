package com.aircargo.bookingservice.infrastructure.persistence;

import com.aircargo.bookingservice.application.dto.BookingDTO;
import com.aircargo.bookingservice.domain.model.Booking;
import com.aircargo.bookingservice.domain.repository.BookingRepository;
import com.aircargo.bookingservice.infrastructure.persistence.entity.BookingJpaEntity;
import com.aircargo.bookingservice.infrastructure.persistence.repository.BookingJpaRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class BookingJpaAdapter implements BookingRepository {

    private final BookingJpaRepository jpaRepository;

    public BookingJpaAdapter(BookingJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    @CacheEvict(value = "bookings", allEntries = true)
    public Booking save(Booking booking) {
        BookingJpaEntity entity = toEntity(booking);
        BookingJpaEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "bookings", key = "#id")
    public Optional<Booking> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findByMawbId(UUID mawbId) {
        return jpaRepository.findByMawbId(mawbId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findByFlightId(UUID flightId) {
        return jpaRepository.findByFlightId(flightId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findByAirlineId(UUID airlineId) {
        return jpaRepository.findByAirlineId(airlineId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Booking> findByFlightId(UUID flightId, Pageable pageable) {
        return jpaRepository.findByFlightId(flightId, pageable).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Booking> findByAirlineId(UUID airlineId, Pageable pageable) {
        return jpaRepository.findByAirlineId(airlineId, pageable).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Booking> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findAll() {
        return jpaRepository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    @Transactional
    @CacheEvict(value = "bookings", allEntries = true)
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return jpaRepository.count();
    }

    private BookingJpaEntity toEntity(Booking booking) {
        BookingJpaEntity entity = new BookingJpaEntity();
        entity.setId(booking.getId());
        entity.setVersion(booking.getVersion());
        entity.setAirlineId(booking.getAirlineId());
        entity.setFlightId(booking.getFlightId());
        entity.setMawbId(booking.getMawbId());
        entity.setClientName(booking.getClientName());
        entity.setContactName(booking.getContactName());
        entity.setCnee(booking.getCnee());
        entity.setShipperName(booking.getShipperName());
        entity.setAwbNumber(booking.getAwbNumber());
        entity.setSkids(booking.getSkids());
        entity.setUnits(booking.getUnits());
        entity.setEaType(booking.getEaType());
        entity.setReservedKg(booking.getReservedKg());
        entity.setConfirmedKg(booking.getConfirmedKg());
        entity.setReceivedKg(booking.getReceivedKg());
        entity.setFulfillmentPct(booking.getFulfillmentPct());
        entity.setDestination(booking.getDestination());
        entity.setPriority(booking.getPriority());
        entity.setCommodityType(booking.getCommodityType());
        entity.setDayReceived(booking.getDayReceived());
        entity.setTimeHours(booking.getTimeHours());
        entity.setPositions(booking.getPositions());
        entity.setRealPositions(booking.getRealPositions());
        entity.setLastWeekKg(booking.getLastWeekKg());
        entity.setLastWeekPositions(booking.getLastWeekPositions());
        entity.setIsConfirmed(booking.getIsConfirmed());
        entity.setNotes(booking.getNotes());
        entity.setCreatedAt(booking.getCreatedAt());
        entity.setUpdatedAt(booking.getUpdatedAt());
        return entity;
    }

    private Booking toDomain(BookingJpaEntity entity) {
        Booking booking = new Booking();
        booking.setId(entity.getId());
        booking.setVersion(entity.getVersion());
        booking.setAirlineId(entity.getAirlineId());
        booking.setFlightId(entity.getFlightId());
        booking.setMawbId(entity.getMawbId());
        booking.setClientName(entity.getClientName());
        booking.setContactName(entity.getContactName());
        booking.setCnee(entity.getCnee());
        booking.setShipperName(entity.getShipperName());
        booking.setAwbNumber(entity.getAwbNumber());
        booking.setSkids(entity.getSkids());
        booking.setUnits(entity.getUnits());
        booking.setEaType(entity.getEaType());
        booking.setReservedKg(entity.getReservedKg());
        booking.setConfirmedKg(entity.getConfirmedKg());
        booking.setReceivedKg(entity.getReceivedKg());
        booking.setFulfillmentPct(entity.getFulfillmentPct());
        booking.setDestination(entity.getDestination());
        booking.setPriority(entity.getPriority());
        booking.setCommodityType(entity.getCommodityType());
        booking.setDayReceived(entity.getDayReceived());
        booking.setTimeHours(entity.getTimeHours());
        booking.setPositions(entity.getPositions());
        booking.setRealPositions(entity.getRealPositions());
        booking.setLastWeekKg(entity.getLastWeekKg());
        booking.setLastWeekPositions(entity.getLastWeekPositions());
        booking.setIsConfirmed(entity.getIsConfirmed());
        booking.setNotes(entity.getNotes());
        booking.setCreatedAt(entity.getCreatedAt());
        booking.setUpdatedAt(entity.getUpdatedAt());
        return booking;
    }
}

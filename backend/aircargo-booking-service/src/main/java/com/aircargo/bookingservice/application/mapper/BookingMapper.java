package com.aircargo.bookingservice.application.mapper;

import com.aircargo.bookingservice.application.dto.BookingDTO;
import com.aircargo.bookingservice.domain.model.Booking;

import java.math.BigDecimal;

/** Mapeo DTO↔dominio compartido por los lados command y query (paso 2 CQRS). */
public final class BookingMapper {

    private static final BigDecimal FULFILLMENT_CAP = BigDecimal.valueOf(9999.9999);

    private BookingMapper() {}

    public static BigDecimal cappedFulfillment(BigDecimal fp) {
        if (fp == null) return null;
        return fp.compareTo(FULFILLMENT_CAP) > 0 ? FULFILLMENT_CAP : fp;
    }

    public static BookingDTO toDTO(Booking booking) {
        BookingDTO dto = new BookingDTO();
        dto.setId(booking.getId());
        dto.setAirlineId(booking.getAirlineId());
        dto.setFlightId(booking.getFlightId());
        dto.setMawbId(booking.getMawbId());
        dto.setClientName(booking.getClientName());
        dto.setContactName(booking.getContactName());
        dto.setCnee(booking.getCnee());
        dto.setShipperName(booking.getShipperName());
        dto.setAwbNumber(booking.getAwbNumber());
        dto.setSkids(booking.getSkids());
        dto.setUnits(booking.getUnits());
        dto.setEaType(booking.getEaType());
        dto.setReservedKg(booking.getReservedKg());
        dto.setConfirmedKg(booking.getConfirmedKg());
        dto.setReceivedKg(booking.getReceivedKg());
        dto.setFulfillmentPct(booking.getFulfillmentPct());
        dto.setDestination(booking.getDestination());
        dto.setPriority(booking.getPriority());
        dto.setCommodityType(booking.getCommodityType());
        dto.setDayReceived(booking.getDayReceived());
        dto.setTimeHours(booking.getTimeHours());
        dto.setPositions(booking.getPositions());
        dto.setRealPositions(booking.getRealPositions());
        dto.setLastWeekKg(booking.getLastWeekKg());
        dto.setLastWeekPositions(booking.getLastWeekPositions());
        dto.setIsConfirmed(booking.getIsConfirmed());
        dto.setNotes(booking.getNotes());
        dto.setCreatedAt(booking.getCreatedAt());
        dto.setUpdatedAt(booking.getUpdatedAt());
        return dto;
    }

    public static Booking toEntity(BookingDTO dto) {
        Booking entity = new Booking();
        entity.setId(dto.getId());
        entity.setAirlineId(dto.getAirlineId());
        entity.setFlightId(dto.getFlightId());
        entity.setMawbId(dto.getMawbId());
        entity.setClientName(dto.getClientName());
        entity.setContactName(dto.getContactName());
        entity.setCnee(dto.getCnee());
        entity.setShipperName(dto.getShipperName());
        entity.setAwbNumber(dto.getAwbNumber());
        entity.setSkids(dto.getSkids());
        entity.setUnits(dto.getUnits());
        entity.setEaType(dto.getEaType());
        entity.setReservedKg(dto.getReservedKg());
        entity.setConfirmedKg(dto.getConfirmedKg());
        entity.setReceivedKg(dto.getReceivedKg());
        if (dto.getFulfillmentPct() != null) {
            BigDecimal fp = dto.getFulfillmentPct();
            if (fp.compareTo(BigDecimal.valueOf(9999.9999)) > 0) {
                fp = BigDecimal.valueOf(9999.9999);
            }
            entity.setFulfillmentPct(fp);
        }
        entity.setDestination(dto.getDestination());
        entity.setPriority(dto.getPriority());
        entity.setCommodityType(dto.getCommodityType());
        entity.setDayReceived(dto.getDayReceived());
        entity.setTimeHours(dto.getTimeHours());
        entity.setPositions(dto.getPositions());
        entity.setRealPositions(dto.getRealPositions());
        entity.setLastWeekKg(dto.getLastWeekKg());
        entity.setLastWeekPositions(dto.getLastWeekPositions());
        entity.setIsConfirmed(dto.getIsConfirmed() != null ? dto.getIsConfirmed() : false);
        entity.setNotes(dto.getNotes());
        return entity;
    }
}

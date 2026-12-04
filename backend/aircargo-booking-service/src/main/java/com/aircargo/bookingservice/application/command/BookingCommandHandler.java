package com.aircargo.bookingservice.application.command;

import com.aircargo.bookingservice.application.dto.BookingDTO;
import com.aircargo.bookingservice.application.mapper.BookingMapper;
import com.aircargo.bookingservice.application.port.BookingIntegrationPort;
import com.aircargo.bookingservice.domain.model.Booking;
import com.aircargo.bookingservice.domain.repository.BookingRepository;
import org.springframework.cache.annotation.CacheEvict;

import java.util.Optional;
import java.util.UUID;

/**
 * Lado COMMAND del servicio de bookings (paso 2 CQRS): única vía de mutación.
 * Publica los eventos de integración y sincroniza la MAWB; cada comando
 * invalida la caché de lecturas.
 */
public class BookingCommandHandler {

    private final BookingRepository bookingRepository;
    private final BookingIntegrationPort integrationPort;

    public BookingCommandHandler(BookingRepository bookingRepository, BookingIntegrationPort integrationPort) {
        this.bookingRepository = bookingRepository;
        this.integrationPort = integrationPort;
    }

    @CacheEvict(value = "bookings", allEntries = true)
    public BookingDTO create(BookingDTO dto) {
        // La aerolínea se deriva del vuelo cuando el cliente no la envía.
        if (dto.getAirlineId() == null && dto.getFlightId() != null) {
            BookingIntegrationPort.FlightInfo info = integrationPort.flightInfo(dto.getFlightId());
            if (info != null) {
                dto.setAirlineId(info.airlineId());
            }
        }
        Booking saved = bookingRepository.save(BookingMapper.toEntity(dto));
        return BookingMapper.toDTO(saved);
    }

    @CacheEvict(value = "bookings", allEntries = true)
    public Optional<BookingDTO> update(UUID id, BookingDTO dto) {
        return bookingRepository.findById(id)
                .map(existing -> {
                    if (dto.getAirlineId() != null) existing.setAirlineId(dto.getAirlineId());
                    if (dto.getFlightId() != null) existing.setFlightId(dto.getFlightId());
                    if (dto.getMawbId() != null) existing.setMawbId(dto.getMawbId());
                    if (dto.getClientName() != null) existing.setClientName(dto.getClientName());
                    if (dto.getContactName() != null) existing.setContactName(dto.getContactName());
                    if (dto.getCnee() != null) existing.setCnee(dto.getCnee());
                    if (dto.getShipperName() != null) existing.setShipperName(dto.getShipperName());
                    if (dto.getAwbNumber() != null) existing.setAwbNumber(dto.getAwbNumber());
                    if (dto.getSkids() != null) existing.setSkids(dto.getSkids());
                    if (dto.getUnits() != null) existing.setUnits(dto.getUnits());
                    if (dto.getEaType() != null) existing.setEaType(dto.getEaType());
                    if (dto.getReservedKg() != null) existing.setReservedKg(dto.getReservedKg());
                    if (dto.getConfirmedKg() != null) existing.setConfirmedKg(dto.getConfirmedKg());
                    if (dto.getReceivedKg() != null) existing.setReceivedKg(dto.getReceivedKg());
                    if (dto.getFulfillmentPct() != null) {
                        existing.setFulfillmentPct(BookingMapper.cappedFulfillment(dto.getFulfillmentPct()));
                    }
                    if (dto.getDestination() != null) existing.setDestination(dto.getDestination());
                    if (dto.getPriority() != null) existing.setPriority(dto.getPriority());
                    if (dto.getCommodityType() != null) existing.setCommodityType(dto.getCommodityType());
                    if (dto.getDayReceived() != null) existing.setDayReceived(dto.getDayReceived());
                    if (dto.getTimeHours() != null) existing.setTimeHours(dto.getTimeHours());
                    if (dto.getPositions() != null) existing.setPositions(dto.getPositions());
                    if (dto.getRealPositions() != null) existing.setRealPositions(dto.getRealPositions());
                    if (dto.getLastWeekKg() != null) existing.setLastWeekKg(dto.getLastWeekKg());
                    if (dto.getLastWeekPositions() != null) existing.setLastWeekPositions(dto.getLastWeekPositions());
                    if (dto.getIsConfirmed() != null) existing.setIsConfirmed(dto.getIsConfirmed());
                    if (dto.getNotes() != null) existing.setNotes(dto.getNotes());
                    Booking saved = bookingRepository.save(existing);

                    // Mantiene la MAWB alineada cuando cambian datos que ésta refleja.
                    if (dto.getAwbNumber() != null || dto.getCommodityType() != null
                            || dto.getDestination() != null || dto.getSkids() != null) {
                        syncMawb(saved);
                    }
                    // Notifica a los consumidores (notificaciones, recibos).
                    if (dto.getAwbNumber() != null) {
                        integrationPort.publishAwbUpdated(saved.getId(), saved.getAwbNumber(), saved.getFlightId());
                    }
                    return BookingMapper.toDTO(saved);
                });
    }

    @CacheEvict(value = "bookings", allEntries = true)
    public Optional<BookingDTO> updateAwb(UUID id, String awbNumber) {
        return bookingRepository.findById(id)
                .map(booking -> {
                    booking.setAwbNumber(awbNumber);
                    Booking saved = bookingRepository.save(booking);
                    syncMawb(saved);
                    integrationPort.publishAwbUpdated(saved.getId(), awbNumber, saved.getFlightId());
                    return BookingMapper.toDTO(saved);
                });
    }

    @CacheEvict(value = "bookings", allEntries = true)
    public boolean delete(UUID id) {
        if (!bookingRepository.existsById(id)) return false;
        bookingRepository.deleteById(id);
        return true;
    }

    /** Sincroniza la MAWB del booking (best-effort: nunca rompe el guardado). */
    private void syncMawb(Booking booking) {
        if (booking.getAwbNumber() == null || booking.getAwbNumber().isBlank()) return;

        BookingIntegrationPort.FlightInfo info = booking.getFlightId() != null
                ? integrationPort.flightInfo(booking.getFlightId())
                : null;
        String origin = info != null ? info.origin() : null;
        String destination = booking.getDestination() != null
                ? booking.getDestination()
                : (info != null ? info.destination() : null);
        UUID airlineId = booking.getAirlineId() != null
                ? booking.getAirlineId()
                : (info != null ? info.airlineId() : null);
        String commodity = booking.getCommodityType() != null ? booking.getCommodityType().name() : null;

        UUID mawbId = integrationPort.syncMawb(new BookingIntegrationPort.MawbSync(
                booking.getAwbNumber(), booking.getFlightId(), airlineId,
                origin, destination, booking.getSkids(), commodity));

        if (mawbId != null && !mawbId.equals(booking.getMawbId())) {
            booking.setMawbId(mawbId);
            bookingRepository.save(booking);
        }
    }

}

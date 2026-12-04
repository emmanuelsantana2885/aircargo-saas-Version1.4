package com.aircargo.bookingservice.infrastructure.integration;

import com.aircargo.bookingservice.application.port.BookingIntegrationPort;
import com.aircargo.bookingservice.infrastructure.config.RabbitConfig;
import com.aircargo.common.entity.CommodityType;
import com.aircargo.common.event.BookingAwbUpdatedEvent;
import com.aircargo.feign.client.FlightClient;
import com.aircargo.feign.client.MawbClient;
import com.aircargo.feign.dto.MawbDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Adaptador de infraestructura del {@link BookingIntegrationPort}.
 * Concentra las llamadas Feign a flight/mawb y la publicación AMQP, de modo que
 * la capa de aplicación no conozca esos detalles.
 */
@Component
public class BookingIntegrationAdapter implements BookingIntegrationPort {

    private static final Logger log = LoggerFactory.getLogger(BookingIntegrationAdapter.class);

    private final FlightClient flightClient;
    private final MawbClient mawbClient;
    private final RabbitTemplate rabbitTemplate;

    public BookingIntegrationAdapter(FlightClient flightClient, MawbClient mawbClient,
                                     RabbitTemplate rabbitTemplate) {
        this.flightClient = flightClient;
        this.mawbClient = mawbClient;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public FlightInfo flightInfo(UUID flightId) {
        if (flightId == null) return null;
        try {
            var flight = flightClient.getFlightById(flightId);
            if (flight == null) return null;
            return new FlightInfo(flight.getAirlineId(), flight.getOrigin(), flight.getDestination());
        } catch (Exception e) {
            log.warn("Could not fetch flight {}: {}", flightId, e.getMessage());
            return null;
        }
    }

    @Override
    public UUID syncMawb(MawbSync sync) {
        if (sync == null || sync.awbNumber() == null || sync.awbNumber().isBlank()) return null;

        MawbDTO mawb = null;
        try {
            mawb = mawbClient.getMawbByAwbNumber(sync.awbNumber());
        } catch (Exception e) {
            log.info("MAWB {} not found, will create", sync.awbNumber());
        }

        try {
            if (mawb == null) {
                MawbDTO createDto = new MawbDTO();
                createDto.setAwbNumber(sync.awbNumber());
                createDto.setFlightId(sync.flightId());
                createDto.setAirlineId(sync.airlineId());
                createDto.setOrigin(sync.origin());
                createDto.setDestination(sync.destination());
                createDto.setPieces(sync.pieces() != null ? sync.pieces() : 1);
                createDto.setCommodityType(sync.commodity() != null ? sync.commodity() : CommodityType.GENERAL.name());
                createDto.setStatus("BOOKED");
                mawb = mawbClient.createMawb(createDto);
                log.info("Created MAWB {} from booking sync", sync.awbNumber());
            } else {
                boolean updated = false;
                if (sync.commodity() != null && !sync.commodity().equals(mawb.getCommodityType())) {
                    mawb.setCommodityType(sync.commodity());
                    updated = true;
                }
                if (sync.destination() != null && !sync.destination().equals(mawb.getDestination())) {
                    mawb.setDestination(sync.destination());
                    updated = true;
                }
                if (sync.pieces() != null && !sync.pieces().equals(mawb.getPieces())) {
                    mawb.setPieces(sync.pieces());
                    updated = true;
                }
                if (updated) {
                    mawbClient.updateMawb(mawb.getId(), mawb);
                    log.info("Updated MAWB {} from booking sync", sync.awbNumber());
                }
            }
            return mawb != null ? mawb.getId() : null;
        } catch (Exception e) {
            log.warn("Failed to sync MAWB {}: {}", sync.awbNumber(), e.getMessage());
            return null;
        }
    }

    @Override
    public void publishAwbUpdated(UUID bookingId, String awbNumber, UUID flightId) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.AWB_UPDATED_KEY,
                    new BookingAwbUpdatedEvent(bookingId, awbNumber, flightId));
        } catch (Exception e) {
            log.warn("Failed to publish booking.awb.updated for booking {}: {}", bookingId, e.getMessage());
        }
    }
}

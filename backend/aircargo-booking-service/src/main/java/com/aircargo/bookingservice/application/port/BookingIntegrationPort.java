package com.aircargo.bookingservice.application.port;

import java.util.UUID;

/**
 * Puerto de salida de la capa de aplicación hacia colaboradores externos:
 * flight-service y mawb-service (Feign) y el bus de eventos (AMQP).
 *
 * La capa de aplicación depende de esta interfaz, no de Feign ni de RabbitTemplate;
 * el adaptador que la implementa vive en infrastructure.
 */
public interface BookingIntegrationPort {

    /**
     * Datos del vuelo necesarios para sincronizar un booking.
     * Devuelve {@code null} si el vuelo no se pudo resolver (best-effort).
     */
    record FlightInfo(UUID airlineId, String origin, String destination) {}

    /** Datos con los que se crea/actualiza la MAWB asociada al booking. */
    record MawbSync(String awbNumber, UUID flightId, UUID airlineId,
                    String origin, String destination, Integer pieces, String commodity) {}

    /** Consulta el vuelo. Never throws: devuelve {@code null} si el servicio no responde. */
    FlightInfo flightInfo(UUID flightId);

    /**
     * Crea la MAWB si no existe o actualiza commodity/destino/piezas si difieren.
     * Devuelve el id de la MAWB resultante, o {@code null} si no se pudo sincronizar.
     */
    UUID syncMawb(MawbSync sync);

    /** Publica booking.awb.updated. Never throws (best-effort). */
    void publishAwbUpdated(UUID bookingId, String awbNumber, UUID flightId);
}

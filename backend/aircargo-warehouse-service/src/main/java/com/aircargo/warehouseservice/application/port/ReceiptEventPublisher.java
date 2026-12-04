package com.aircargo.warehouseservice.application.port;

import java.util.UUID;

/**
 * Publicación de eventos de recibo. La implementación concreta (AMQP) es un detalle
 * de infraestructura; el caso de uso sólo declara el hecho de negocio.
 */
public interface ReceiptEventPublisher {

    /**
     * Notifica que un recibo fue emitido o actualizado.
     *
     * @param receiptId identidad del recibo
     * @param mawbId    MAWB asociada (puede ser null)
     * @param mawbNumber número de la MAWB (puede ser null)
     * @param completed si el recibo cumple los criterios de completitud
     */
    void receiptCreated(UUID receiptId, UUID mawbId, String mawbNumber, boolean completed);
}

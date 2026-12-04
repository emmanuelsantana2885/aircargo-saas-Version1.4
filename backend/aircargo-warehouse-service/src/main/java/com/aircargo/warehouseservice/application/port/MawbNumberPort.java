package com.aircargo.warehouseservice.application.port;

import java.util.UUID;

/** Resolución del número de MAWB (AWB) asociado a un recibo. */
public interface MawbNumberPort {

    /**
     * @param mawbId        identificador de la MAWB (puede ser null)
     * @param storedNumber  número ya persistido en el recibo (tiene prioridad)
     * @return el número resuelto o null si no se puede determinar
     */
    String resolve(UUID mawbId, String storedNumber);
}

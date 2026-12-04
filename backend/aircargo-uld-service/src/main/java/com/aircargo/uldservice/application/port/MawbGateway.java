package com.aircargo.uldservice.application.port;

import java.util.Optional;
import java.util.UUID;

/**
 * Acceso a la MAWB/HAWB como fuente de verdad externa.
 * Los adaptadores traducen al contrato Feign; el núcleo solo ve estos datos.
 */
public interface MawbGateway {

    /** Busca una MAWB por su número tal cual se escaneó (sin normalizar). */
    Optional<MawbRef> findByAwbNumber(String awbNumber);

    Optional<MawbRef> findById(UUID mawbId);

    /** Busca una HAWB por su número tal cual se escaneó. */
    Optional<HawbRef> findByHawbNumber(String hawbNumber);

    /** Actualiza el estado de la MAWB (best-effort, se registra en log si falla). */
    void updateStatus(UUID mawbId, String status);

    record MawbRef(UUID id, String awbNumber, String shipperName, String consigneeName,
                   String commodityType, String destination, Integer pieces, String status) {
    }

    record HawbRef(UUID id, UUID mawbId, String hawbNumber) {
    }
}

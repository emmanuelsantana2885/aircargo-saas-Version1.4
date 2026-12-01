package com.aircargo.common.idempotency;

/**
 * Respuesta ya emitida para una {@code Idempotency-Key}, tal como quedó guardada.
 *
 * @param status código HTTP original (201 para emit, 200 para scan)
 * @param body   cuerpo JSON serializado de la respuesta original
 */
public record StoredResponse(int status, String body) {
}

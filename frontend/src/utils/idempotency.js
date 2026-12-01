/**
 * Clave de idempotencia por ACCIÓN del usuario (no por petición).
 *
 * El backend guarda la respuesta de la primera ejecución: si el navegador, un
 * proxy o un reintento de red reenvía la misma petición con la misma clave,
 * recibe la respuesta original en vez de crear un recibo/pieza duplicados.
 */
export function newIdempotencyKey() {
  const webCrypto = globalThis.crypto
  if (webCrypto && typeof webCrypto.randomUUID === 'function') {
    return webCrypto.randomUUID()
  }
  return `idem-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

export function idempotencyHeaders(key) {
  return key ? { 'Idempotency-Key': key } : {}
}

package com.aircargo.common.auth;

import org.springframework.security.access.AccessDeniedException;

import java.util.UUID;

/**
 * Regla ÚNICA de aislamiento por aerolínea (multi-tenant) del lado servidor.
 *
 * <p>Antes de este helper, los listados aceptaban {@code ?airlineId=...} como un
 * filtro opcional que el cliente decidía: omitirlo devolvía los datos de TODAS
 * las aerolíneas. Aquí el valor efectivo se deriva del principal autenticado:
 *
 * <ul>
 *   <li><b>SUPER_USER</b> y los tokens de servicio ({@code service:*}) conservan
 *       visión global: son cuentas de sistema, no de un cliente.</li>
 *   <li>El resto de roles queda fijado a su propia aerolínea, aunque envíen otra
 *       en el query param (el parámetro se ignora, no se rechaza, para no romper
 *       clientes que lo mandan por inercia).</li>
 * </ul>
 *
 * <p>La autenticación NO es responsabilidad de esta clase: cuando el principal
 * es {@code null} se asume que la cadena de seguridad ya rechazó la petición y
 * se mantiene el comportamiento previo (necesario para tests con perfil
 * {@code test} y para llamadas internas sin contexto). La autorización
 * definitiva vive en {@code SecurityConfig}; esto solo evita la fuga
 * horizontal entre clientes autenticados.
 */
public final class AirlineScope {

    /** Rol con visión global entre aerolíneas. */
    public static final String SYSTEM_ROLE = "SUPER_USER";
    /** Prefijo del subject de los tokens service-to-service. */
    public static final String SERVICE_SUBJECT_PREFIX = "service:";

    private AirlineScope() {
    }

    /** True si el principal puede ver datos de cualquier aerolínea. */
    public static boolean isSystem(UserPrincipal principal) {
        if (principal == null) {
            return true;
        }
        return (principal.userId() != null && principal.userId().startsWith(SERVICE_SUBJECT_PREFIX))
                || SYSTEM_ROLE.equals(principal.role());
    }

    /**
     * Aerolínea efectiva para una consulta de listado.
     *
     * @param principal usuario autenticado (null en contextos sin seguridad)
     * @param requested valor enviado por el cliente; solo se respeta para
     *                  cuentas de sistema
     * @return aerolínea a filtrar (null = sin filtro)
     * @throws AccessDeniedException si un usuario normal no tiene aerolínea
     *                               asignada (token manipulado o cuenta legacy)
     */
    public static UUID resolveAirlineId(UserPrincipal principal, UUID requested) {
        if (isSystem(principal)) {
            return requested;
        }
        UUID own = principal.getAirlineIdAsUuid();
        if (own == null) {
            throw new AccessDeniedException("La cuenta no tiene aerolínea asignada");
        }
        return own;
    }

    /**
     * True si el principal puede ver un recurso que pertenece a
     * {@code resourceAirlineId}. Se usa en los {@code GET /{id}} y en las
     * mutaciones por id para no confirmar la existencia de recursos ajenos
     * (el controlador responde 404, no 403).
     */
    public static boolean canAccess(UserPrincipal principal, UUID resourceAirlineId) {
        if (isSystem(principal)) {
            return true;
        }
        UUID own = principal.getAirlineIdAsUuid();
        return own != null && own.equals(resourceAirlineId);
    }
}

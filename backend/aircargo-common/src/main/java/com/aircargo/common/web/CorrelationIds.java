package com.aircargo.common.web;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Reglas compartidas del identificador de correlación (SDD Paso 6).
 *
 * <p>El id llega del gateway en la cabecera {@code X-Correlation-Id}. Se acepta
 * solo si es un token corto y seguro: si un cliente envía basura (saltos de
 * línea, espacios, megabytes de texto) se descarta y se genera uno nuevo, de
 * modo que nunca se inyecta contenido no confiable en la cabecera de respuesta
 * ni en el MDC de los logs.</p>
 */
public final class CorrelationIds {

    /** Cabecera estándar usada por el gateway, los servicios y las integraciones. */
    public static final String HEADER = "X-Correlation-Id";

    /** Clave del MDC que el patrón de log de cada servicio imprime. */
    public static final String MDC_KEY = "correlationId";

    /**
     * Atributo de la petición servlet donde el filtro guarda el id.
     *
     * <p>El MDC es la vía principal, pero es un thread-local: cualquier llamada
     * que se construya fuera del hilo de la petición (o que pierda el MDC) lo
     * dejaría fuera de la traza. El atributo viaja siempre con la petición, así
     * que el interceptor Feign puede recuperarlo con {@code RequestContextHolder}.</p>
     */
    public static final String REQUEST_ATTR = "com.aircargo.common.correlationId";

    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    private static final String EMPTY = "{-}";

    private CorrelationIds() {
    }

    /** Devuelve el id recibido si es seguro; si no, genera uno nuevo. */
    public static String resolve(String candidate) {
        if (candidate != null && SAFE.matcher(candidate).matches()) {
            return candidate;
        }
        return generate();
    }

    public static String generate() {
        return UUID.randomUUID().toString();
    }

    /**
     * Valor listo para el MDC: los filtros deben limpiar con {@code MDC.remove}
     * en {@code finally}, no escribir este marcador.
     */
    public static String mdcValueOrEmpty() {
        return EMPTY;
    }

    /** El id es válido si respeta el formato seguro (sin control de flujo). */
    public static boolean isSafe(String candidate) {
        return candidate != null && SAFE.matcher(candidate).matches();
    }
}

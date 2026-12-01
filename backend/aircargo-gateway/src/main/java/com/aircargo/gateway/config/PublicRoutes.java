package com.aircargo.gateway.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Única fuente de verdad de las rutas públicas del gateway.
 *
 * <p>Antes {@code SecurityConfig} y {@code JwtGatewayFilter} mantenían listas
 * separadas que se desincronizaron (el filtro no conocía las rutas de Swagger y
 * la cadena de seguridad no conocía la recuperación de MFA). Ambas consumen
 * ahora esta clase: una ruta nueva se añade en un solo sitio.
 *
 * <p>La comparación es exacta para rutas concretas y por prefijo solo para
 * familias de endpoints (MFA, recuperación, catálogo, Swagger), de modo que
 * {@code /api/auth/loginX} no se cuele como público.
 */
public final class PublicRoutes {

    /** Rutas públicas exactas. */
    public static final Set<String> EXACT = Set.of(
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/set-password",
            "/api/auth/set-password-token",
            "/api/catalog",
            "/actuator/health"
    );

    /** Familias públicas (se comparan por prefijo). */
    public static final List<String> PREFIXES = List.of(
            "/api/auth/reset-password/",
            "/api/auth/mfa/enroll/",
            "/api/auth/mfa/recovery/",
            "/api/catalog/",
            "/fallback/",
            "/actuator/health/",
            "/swagger-ui/",
            "/v3/api-docs",
            "/webjars/"
    );

    private PublicRoutes() {
    }

    public static boolean isPublic(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        return EXACT.contains(path) || PREFIXES.stream().anyMatch(path::startsWith);
    }

    /** Patrones para {@code pathMatchers(...)} de Spring Security. */
    public static String[] patterns() {
        List<String> patterns = new ArrayList<>(EXACT);
        PREFIXES.forEach(prefix -> patterns.add(prefix + "**"));
        return patterns.toArray(String[]::new);
    }
}

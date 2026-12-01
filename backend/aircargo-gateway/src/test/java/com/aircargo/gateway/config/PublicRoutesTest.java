package com.aircargo.gateway.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guard de deriva: las rutas públicas se definen una sola vez y no deben
 * abrir endpoints de negocio ni colar prefijos parecidos.
 */
class PublicRoutesTest {

    @Test
    void authAndSwaggerRoutesArePublic() {
        assertTrue(PublicRoutes.isPublic("/api/auth/login"));
        assertTrue(PublicRoutes.isPublic("/api/auth/refresh"));
        assertTrue(PublicRoutes.isPublic("/api/auth/mfa/recovery/request"));
        assertTrue(PublicRoutes.isPublic("/api/auth/mfa/enroll/setup"));
        assertTrue(PublicRoutes.isPublic("/v3/api-docs/swagger-config"));
        assertTrue(PublicRoutes.isPublic("/actuator/health"));
    }

    @Test
    void businessEndpointsAreNotPublic() {
        assertFalse(PublicRoutes.isPublic("/api/mawbs"));
        assertFalse(PublicRoutes.isPublic("/api/ulds/flight/1/dispatch"));
        assertFalse(PublicRoutes.isPublic("/api/users"));
        assertFalse(PublicRoutes.isPublic("/actuator/gateway/routes"));
    }

    @Test
    void lookalikePrefixesDoNotSneakIn() {
        assertFalse(PublicRoutes.isPublic("/api/auth/login-as-admin"));
        assertFalse(PublicRoutes.isPublic("/api/auth/refreshment"));
    }

    @Test
    void patternsCoverEveryPublicRoute() {
        String[] patterns = PublicRoutes.patterns();
        assertEquals(PublicRoutes.EXACT.size() + PublicRoutes.PREFIXES.size(), patterns.length);
        for (String prefix : PublicRoutes.PREFIXES) {
            assertTrue(java.util.Arrays.asList(patterns).contains(prefix + "**"));
        }
    }
}

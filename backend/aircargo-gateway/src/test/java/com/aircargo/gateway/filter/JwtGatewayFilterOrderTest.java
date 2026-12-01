package com.aircargo.gateway.filter;

import com.aircargo.common.auth.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.web.server.WebFilter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Regresión del 401 universal del gateway.
 *
 * <p>{@code SecurityConfig} autoriza cualquier ruta no pública sólo si el
 * exchange lleva {@link JwtGatewayFilter#AUTH_USER_ID_ATTR}, la marca que pone
 * este filtro. Mientras fue un {@code GlobalFilter} corría dentro del handler de
 * routing, o sea DESPUÉS de que Spring Security evaluara la petición: el
 * atributo no existía todavía y toda petición autenticada devolvía 401 con el
 * cuerpo vacío del entry point.
 *
 * <p>El contrato que fija este test: el filtro es un {@code WebFilter} y su
 * orden es anterior al de la cadena de seguridad ({@code -100}).
 */
class JwtGatewayFilterOrderTest {

    private static final int SECURITY_CHAIN_ORDER = -100;

    @Test
    void isAWebFilterSoItRunsBeforeTheAuthorisationDecision() {
        JwtGatewayFilter filter = new JwtGatewayFilter(mock(JwtUtil.class));

        assertInstanceOf(WebFilter.class, filter);
        assertFalse(filter instanceof GlobalFilter,
                "Como GlobalFilter corre después de Spring Security y el atributo de autenticación llega tarde");
    }

    @Test
    void runsBeforeTheSecurityFilterChain() {
        JwtGatewayFilter filter = new JwtGatewayFilter(mock(JwtUtil.class));

        assertTrue(filter.getOrder() < SECURITY_CHAIN_ORDER,
                "El orden debe ser menor que " + SECURITY_CHAIN_ORDER + " (WebFilterChainProxy), era " + filter.getOrder());
    }
}

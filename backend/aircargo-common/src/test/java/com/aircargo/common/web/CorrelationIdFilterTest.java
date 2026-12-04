package com.aircargo.common.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guard del Paso 6 del SDD: el id de correlación debe propagarse a los logs,
 * devolverse al cliente y — tan importante — no aceptar valores del cliente que
 * se puedan inyectar en la cabecera de respuesta.
 */
class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @AfterEach
    void clear() {
        MDC.clear();
    }

    @Test
    void resolve_keepsSafeInboundId() {
        assertEquals("abc-123_X.Y", CorrelationIds.resolve("abc-123_X.Y"));
    }

    @Test
    void resolve_replacesUnsafeOrOversizedIds() {
        assertNotEquals("bad id", CorrelationIds.resolve("bad id"));
        assertNotEquals("line\nbreak", CorrelationIds.resolve("line\nbreak"));
        assertNotEquals("ab".repeat(40), CorrelationIds.resolve("ab".repeat(40)));
        assertNotNull(CorrelationIds.resolve(null));
        assertNotNull(CorrelationIds.resolve(""));
    }

    @Test
    void filter_usesInboundIdInMdcAndResponse() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/receipts");
        request.addHeader(CorrelationIds.HEADER, "corr-inbound-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seenInChain = new AtomicReference<>();

        FilterChain chain = (req, res) -> seenInChain.set(MDC.get(CorrelationIds.MDC_KEY));
        filter.doFilter(request, response, chain);

        assertEquals("corr-inbound-1", seenInChain.get(), "el MDC debe llevar el id durante la petición");
        assertEquals("corr-inbound-1", response.getHeader(CorrelationIds.HEADER));
        assertNull(MDC.get(CorrelationIds.MDC_KEY), "el MDC debe limpiarse al salir (no filtrar a otra petición)");
    }

    @Test
    void filter_generatesIdWhenMissing_andClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/receipts");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seenInChain = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> seenInChain.set(MDC.get(CorrelationIds.MDC_KEY)));

        String header = response.getHeader(CorrelationIds.HEADER);
        assertNotNull(header);
        assertEquals(seenInChain.get(), header);
        assertTrue(seenInChain.get().matches("[0-9a-f-]{36}"));
        assertNull(MDC.get(CorrelationIds.MDC_KEY));
    }

    @Test
    void filter_clearsMdcEvenWhenDownstreamFails() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/does-not-matter");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain boom = (req, res) -> {
            throw new IllegalStateException("downstream failure");
        };

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> filter.doFilter(request, response, boom));
        assertNull(MDC.get(CorrelationIds.MDC_KEY));
    }
}

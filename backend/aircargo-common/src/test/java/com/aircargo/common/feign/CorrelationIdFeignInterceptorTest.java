package com.aircargo.common.feign;

import com.aircargo.common.web.CorrelationIds;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** El correlation id debe cruzar de servicio a servicio por Feign (SDD Paso 6). */
class CorrelationIdFeignInterceptorTest {

    private final CorrelationIdFeignInterceptor interceptor = new CorrelationIdFeignInterceptor();

    @AfterEach
    void clear() {
        MDC.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void apply_copiesMdcIntoHeader() {
        MDC.put(CorrelationIds.MDC_KEY, "trace-42");
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertTrue(template.headers().get(CorrelationIds.HEADER).contains("trace-42"));
    }

    @Test
    void apply_addsNothingWithoutCorrelation() {
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertNull(template.headers().get(CorrelationIds.HEADER));
    }

    /**
     * Sin MDC (hilo distinto o MDC limpiado) la traza debe salir del atributo
     * que deja el filtro en la petición: era el caso real de uld-service, donde
     * la llamada a mawb-service llegaba sin cabecera.
     */
    @Test
    void apply_fallsBackToRequestAttributeWhenMdcMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(CorrelationIds.REQUEST_ATTR, "trace-attr-7");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertTrue(template.headers().get(CorrelationIds.HEADER).contains("trace-attr-7"));
    }

    @Test
    void apply_fallsBackToIncomingHeaderWhenMdcAndAttributeMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIds.HEADER, "trace-header-9");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertTrue(template.headers().get(CorrelationIds.HEADER).contains("trace-header-9"));
    }

    @Test
    void apply_ignoresUnsafeIncomingHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIds.HEADER, "con espacios y salto\ninyectado");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertNull(template.headers().get(CorrelationIds.HEADER));
    }
}

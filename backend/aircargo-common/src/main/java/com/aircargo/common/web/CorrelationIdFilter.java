package com.aircargo.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Trazabilidad end-to-end (SDD Paso 6): toma el {@code X-Correlation-Id} que
 * propaga el gateway (o genera uno si no viene), lo publica en el MDC para que
 * TODAS las líneas de log de la petición lo lleven, y lo devuelve en la
 * respuesta para que el cliente pueda citarlo en un reporte de incidente.
 *
 * <p>Se registra por component scan ({@code com.aircargo.common}) en los nueve
 * servicios servlet; el gateway es reactivo y usa su propio filtro.</p>
 */
@Component
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(name = "jakarta.servlet.Filter")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String correlationId = CorrelationIds.resolve(request.getHeader(CorrelationIds.HEADER));
        MDC.put(CorrelationIds.MDC_KEY, correlationId);
        // Además del MDC (thread-local) el id queda en la petición: así las
        // llamadas Feign pueden recuperarlo aunque se ejecuten en otro hilo.
        request.setAttribute(CorrelationIds.REQUEST_ATTR, correlationId);
        // El gateway ya lo devuelve; en llamadas directas al servicio también
        // debe verse, así que se escribe siempre (sobrescribir es idempotente).
        response.setHeader(CorrelationIds.HEADER, correlationId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(CorrelationIds.MDC_KEY);
        }
    }
}

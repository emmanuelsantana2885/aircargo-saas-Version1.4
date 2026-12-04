package com.aircargo.common.feign;

import com.aircargo.common.web.CorrelationIds;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Continúa la traza a través de Feign (SDD Paso 6): la llamada al servicio
 * destino viaja con el mismo {@code X-Correlation-Id} de la petición entrante,
 * de modo que un incidente se puede seguir por los logs de varios servicios sin
 * adivinar el orden.
 *
 * <p>El id se busca primero en el MDC (vía principal, presente en el hilo de la
 * petición) y, si no está, en el atributo que deja {@code CorrelationIdFilter}
 * en la petición actual: un cambio de hilo o una limpieza prematura del MDC
 * dejarían la llamada sin traza, y ese es justo el caso que hay que cubrir.</p>
 */
@Component
public class CorrelationIdFeignInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        String correlationId = resolve();
        if (correlationId != null && !correlationId.isBlank()) {
            template.header(CorrelationIds.HEADER, correlationId);
        }
    }

    private String resolve() {
        String fromMdc = MDC.get(CorrelationIds.MDC_KEY);
        if (fromMdc != null && !fromMdc.isBlank()) {
            return fromMdc;
        }
        return fromRequest();
    }

    private String fromRequest() {
        try {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                Object attribute = attrs.getRequest().getAttribute(CorrelationIds.REQUEST_ATTR);
                if (attribute instanceof String value && !value.isBlank()) {
                    return value;
                }
                String header = attrs.getRequest().getHeader(CorrelationIds.HEADER);
                if (CorrelationIds.isSafe(header)) {
                    return header;
                }
            }
        } catch (Exception ignored) {
            // Sin contexto servlet (procesos async/eventos): la petición no tiene traza entrante.
        }
        return null;
    }
}

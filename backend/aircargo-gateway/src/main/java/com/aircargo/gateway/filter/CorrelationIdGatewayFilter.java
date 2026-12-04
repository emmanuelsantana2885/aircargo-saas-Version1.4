package com.aircargo.gateway.filter;

import com.aircargo.common.web.CorrelationIds;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Trazabilidad end-to-end (SDD Paso 6) en el punto de entrada.
 *
 * <p>Garantiza que TODA petición que cruza el gateway viaje con un
 * {@code X-Correlation-Id} hacia el servicio destino: si el cliente ya lo
 * envía se respeta, si no se genera uno. También se devuelve en la respuesta,
 * así el mismo id aparece en el log del gateway, en los logs del servicio y en
 * lo que ve el operador.</p>
 *
 * <p>Corre antes que {@link JwtGatewayFilter} para que incluso los rechazos por
 * token (401) queden correlados.</p>
 */
@Component
public class CorrelationIdGatewayFilter implements WebFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String correlationId = CorrelationIds.resolve(request.getHeaders().getFirst(CorrelationIds.HEADER));

        ServerHttpRequest mutated = request.mutate()
                .headers(headers -> headers.set(CorrelationIds.HEADER, correlationId))
                .build();
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().set(CorrelationIds.HEADER, correlationId);

        return chain.filter(exchange.mutate().request(mutated).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}

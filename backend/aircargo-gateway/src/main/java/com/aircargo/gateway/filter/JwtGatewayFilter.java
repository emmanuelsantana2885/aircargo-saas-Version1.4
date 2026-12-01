package com.aircargo.gateway.filter;

import com.aircargo.common.auth.JwtUtil;
import com.aircargo.gateway.config.PublicRoutes;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;


@Component
public class JwtGatewayFilter implements WebFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtGatewayFilter.class);

    /**
     * Marca en los atributos del exchange que la petición fue autenticada por
     * este filtro. {@code SecurityConfig} la exige para el resto de rutas, de
     * modo que si este filtro se desregistra o se reordena la API falla
     * CERRADA en vez de quedar abierta.
     */
    public static final String AUTH_USER_ID_ATTR = "aircargo.auth.userId";

    private final JwtUtil jwtUtil;

    public JwtGatewayFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Los preflight CORS llegan sin token y no son peticiones de negocio:
        // los resuelve la cadena de seguridad. Rechazarlos rompería el navegador.
        if (isPublicPath(path) || HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        String token = null;

        // API key de integraciones (BI): preferir cabecera para no dejar el token
        // en logs de nginx, historial del navegador ni cabeceras Referer.
        String apiKey = request.getHeaders().getFirst("X-API-Key");
        if (apiKey == null || apiKey.isBlank()) {
            String legacyQueryKey = request.getQueryParams().getFirst("api_key");
            if (legacyQueryKey != null && !legacyQueryKey.isBlank()) {
                log.warn("api_key en query string está DEPRECADO (usar cabecera X-API-Key): path={}", path);
                apiKey = legacyQueryKey;
            }
        }
        if (apiKey != null && !apiKey.isBlank()) {
            token = apiKey;
        } else if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        } else {
            // Fallback a cookie httpOnly (autenticación por cookies)
            var cookies = request.getCookies();
            if (cookies != null && cookies.containsKey("aircargo_at")) {
                token = cookies.getFirst("aircargo_at").getValue();
            }
        }

        if (token == null || token.isBlank()) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }
        try {
            if (!jwtUtil.isValid(token)) {
                return reject(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
            }

            if (jwtUtil.isRevoked(token)) {
                return reject(exchange, HttpStatus.UNAUTHORIZED, "Token has been revoked");
            }

            Claims claims = jwtUtil.parseToken(token);
            String tokenType = claims.get("tokenType", String.class);
            // Solo los tokens de acceso (o de servicio) pueden autenticar APIs.
            // Un token "enroll" o "refresh" jamás debe autorizar endpoints protegidos.
            if (!"access".equals(tokenType) && !"service".equals(tokenType)) {
                return reject(exchange, HttpStatus.UNAUTHORIZED, "Token type not allowed for API access");
            }
            String userId = claims.getSubject();
            String role = claims.get("role", String.class);
            String airlineId = claims.get("airlineId", String.class);
            String email = claims.get("email", String.class);
            String fullName = claims.get("fullName", String.class);

            exchange.getAttributes().put(AUTH_USER_ID_ATTR, userId != null ? userId : "");

            ServerHttpRequest.Builder builder = request.mutate()
                    .header("X-User-Id", userId != null ? userId : "")
                    .header("X-User-Email", email != null ? email : "")
                    .header("X-User-Role", role != null ? role : "")
                    .header("X-User-Airline-Id", airlineId != null ? airlineId : "")
                    .header("X-User-Full-Name", fullName != null ? fullName : "")
                    .header("X-Forwarded-For", request.getRemoteAddress() != null
                            ? request.getRemoteAddress().getAddress().getHostAddress() : "unknown");

            builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);

            ServerHttpRequest mutatedRequest = builder.build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());

        } catch (Exception e) {
            log.warn("JWT validation failed for path {}: {}", path, e.getMessage());
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Invalid token");
        }
    }

    private boolean isPublicPath(String path) {
        return PublicRoutes.isPublic(path);
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().add("Content-Type", "application/json");
        String body = String.format("{\"error\":\"%s\",\"status\":%d}", message, status.value());
        byte[] bytes = body.getBytes();
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    /**
     * Antes de la cadena de seguridad ({@code WebFilterChainProxy}, orden -100).
     *
     * Este filtro era un {@code GlobalFilter}: corría dentro del handler de
     * routing, es decir DESPUÉS de que Spring Security evaluara la petición.
     * Como {@code SecurityConfig} exige el atributo que este filtro marca para
     * fallar cerrado, TODA petición autenticada acababa en 401. Como WebFilter
     * con orden anterior a la seguridad, la marca existe cuando se autoriza.
     */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}

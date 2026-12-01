package com.aircargo.gateway.filter;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiter por usuario (X-User-Email) y por IP para requests anónimos.
 *
 * Dos backends:
 *  - REDIS (app.gateway.rate-limit.use-redis=true): contador de ventana fija
 *    compartido entre réplicas del gateway (INCR + EXPIRE, ventana de 1 min).
 *    Requerido para HA con 2+ instancias. Fail-open si Redis no responde
 *    (el rate limit nunca debe tumbar el tráfico).
 *  - IN-MEMORY (default): resilience4j por instancia — correcto para 1 réplica.
 *
 * Endpoints sensibles (login, refresh y recuperación de MFA) se rate-limitan
 * por IP con un límite más estricto que el general para prevenir fuerza bruta
 * y bombardeo de correo.
 *
 * IMPORTANTE (anti-spoofing): {@code X-Forwarded-For} SOLO se usa cuando el
 * peer de la conexión está en {@code app.gateway.trusted-proxies}. Si no, se
 * usa la dirección real del socket: un cliente que rota el header no puede
 * multiplicar sus intentos ni esquivar el límite por IP.
 */
@Component
public class RateLimitFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    /** Endpoints exactos que consumen el límite sensible por IP. */
    private static final Set<String> SENSITIVE_PATHS = Set.of(
            "/api/auth/login", "/api/auth/refresh");
    /** Prefijo de la recuperación de MFA (OTP por correo): también sensible. */
    private static final String SENSITIVE_PREFIX = "/api/auth/mfa/recovery/";

    private final Map<String, RateLimiter> userLimiters = new ConcurrentHashMap<>();
    private final Map<String, RateLimiter> ipLimiters = new ConcurrentHashMap<>();

    private final boolean enabled;
    private final int limitPerMinute;
    private final int sensitiveLimitPerMinute;
    private final long timeoutMs;
    private final boolean useRedis;
    private final Set<String> trustedProxies;
    private final ReactiveStringRedisTemplate redis;

    public RateLimitFilter(
            @Value("${app.gateway.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.gateway.rate-limit.limit-per-minute:100}") int limitPerMinute,
            @Value("${app.gateway.rate-limit.sensitive-limit-per-minute:60}") int sensitiveLimitPerMinute,
            @Value("${app.gateway.rate-limit.timeout-ms:50}") long timeoutMs,
            @Value("${app.gateway.rate-limit.use-redis:false}") boolean useRedis,
            @Value("${app.gateway.trusted-proxies:}") String trustedProxies,
            ObjectProvider<ReactiveStringRedisTemplate> redisTemplate) {
        this.enabled = enabled;
        this.limitPerMinute = limitPerMinute;
        this.sensitiveLimitPerMinute = sensitiveLimitPerMinute;
        this.timeoutMs = timeoutMs;
        this.useRedis = useRedis;
        this.trustedProxies = java.util.Arrays.stream(trustedProxies.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        this.redis = useRedis ? redisTemplate.getIfAvailable() : null;
        if (useRedis && this.redis == null) {
            log.warn("rate-limit.use-redis=true pero no hay ReactiveStringRedisTemplate — se usa el límite en memoria");
        }
    }

    private RateLimiterConfig defaultConfig() {
        return RateLimiterConfig.custom()
                .limitForPeriod(limitPerMinute)
                .limitRefreshPeriod(Duration.ofMinutes(1))
                .timeoutDuration(Duration.ofMillis(timeoutMs))
                .build();
    }

    private RateLimiterConfig sensitiveConfig() {
        return RateLimiterConfig.custom()
                .limitForPeriod(sensitiveLimitPerMinute)
                .limitRefreshPeriod(Duration.ofMinutes(1))
                .timeoutDuration(Duration.ofMillis(timeoutMs))
                .build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!enabled) {
            return chain.filter(exchange);
        }
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String email = request.getHeaders().getFirst("X-User-Email");

        // Rate limit sensible por IP (login, refresh, recuperación de MFA)
        if ((email == null || email.isBlank()) && isSensitivePath(path)) {
            String clientIp = resolveClientIp(request);
            if (useRedis && redis != null) {
                return checkRedisSensitive(clientIp)
                        .flatMap(allowed -> allowed
                                ? chain.filter(exchange)
                                : tooManyRequests(exchange, "sensitive:" + clientIp));
            }
            RateLimiter ipLimiter = ipLimiters.computeIfAbsent(clientIp,
                    k -> RateLimiter.of("rl_sens_" + k, sensitiveConfig()));
            if (ipLimiter.acquirePermission()) {
                return chain.filter(exchange);
            }
            return tooManyRequests(exchange, "anonymous");
        }

        if (email == null || email.isBlank()) {
            return chain.filter(exchange);
        }

        if (redis != null) {
            return checkRedis(email)
                    .flatMap(allowed -> allowed
                            ? chain.filter(exchange)
                            : tooManyRequests(exchange, email));
        }

        RateLimiter rateLimiter = userLimiters.computeIfAbsent(email, k ->
                RateLimiter.of("rl_" + k, defaultConfig()));

        if (rateLimiter.acquirePermission()) {
            return chain.filter(exchange);
        }
        return tooManyRequests(exchange, email);
    }

    boolean isSensitivePath(String path) {
        return SENSITIVE_PATHS.contains(path) || path.startsWith(SENSITIVE_PREFIX);
    }

    /**
     * IP del cliente para el rate limit. El header {@code X-Forwarded-For} solo
     * se respeta si el peer directo es un proxy de confianza; si no, un cliente
     * podría rotarlo y multiplicar sus intentos en login/refresh/recovery.
     */
    String resolveClientIp(ServerHttpRequest request) {
        String remoteIp = request.getRemoteAddress() != null
                ? request.getRemoteAddress().getAddress().getHostAddress()
                : "unknown";
        if (!trustedProxies.contains(remoteIp)) {
            return remoteIp;
        }
        String xff = request.getHeaders().getFirst("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return remoteIp;
    }

    /** Ventana fija de 1 minuto compartida en Redis: rl:{email}:{epochMinute}. */
    private Mono<Boolean> checkRedis(String email) {
        String window = Long.toString(Instant.now().getEpochSecond() / 60);
        String key = "rl:" + email + ":" + window;
        return redis.opsForValue().increment(key)
                .flatMap(count -> {
                    if (count != null && count == 1L) {
                        return redis.expire(key, Duration.ofSeconds(70)).thenReturn(count);
                    }
                    return Mono.justOrEmpty(count);
                })
                .map(count -> count <= limitPerMinute)
                .onErrorResume(e -> {
                    log.warn("Rate limit Redis no disponible (fail-open): {}", e.getMessage());
                    return Mono.just(Boolean.TRUE);
                });
    }

    /** Ventana fija para IPs sensibles en Redis: rl:sens:{ip}:{epochMinute}. */
    private Mono<Boolean> checkRedisSensitive(String ip) {
        String window = Long.toString(Instant.now().getEpochSecond() / 60);
        String key = "rl:sens:" + ip + ":" + window;
        return redis.opsForValue().increment(key)
                .flatMap(count -> {
                    if (count != null && count == 1L) {
                        return redis.expire(key, Duration.ofSeconds(70)).thenReturn(count);
                    }
                    return Mono.justOrEmpty(count);
                })
                .map(count -> count <= sensitiveLimitPerMinute)
                .onErrorResume(e -> {
                    log.warn("Rate limit Redis no disponible (fail-open): {}", e.getMessage());
                    return Mono.just(Boolean.TRUE);
                });
    }

    private Mono<Void> tooManyRequests(ServerWebExchange exchange, String identifier) {
        log.warn("Rate limit exceeded for: {}", identifier);
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().add("Content-Type", "application/json");
        response.getHeaders().add("Retry-After", "60");
        String body = "{\"error\":\"Rate limit exceeded. Try again later.\",\"status\":429}";
        byte[] bytes = body.getBytes();
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    @Override
    public int getOrder() {
        return -90;
    }
}

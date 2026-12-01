package com.aircargo.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Anti-spoofing del rate limit: un cliente que rota {@code X-Forwarded-For}
 * desde una IP no confiable no debe poder multiplicar sus intentos.
 */
class RateLimitFilterTest {

    @SuppressWarnings("unchecked")
    private static ObjectProvider<ReactiveStringRedisTemplate> noRedis() {
        ObjectProvider<ReactiveStringRedisTemplate> provider = mock(ObjectProvider.class);
        return provider;
    }

    private static RateLimitFilter filter(String trustedProxies) {
        return new RateLimitFilter(true, 600, 60, 50, false, trustedProxies, noRedis());
    }

    private static ServerHttpRequest requestFrom(String remoteIp, String xff) {
        MockServerHttpRequest.BaseBuilder<?> builder = MockServerHttpRequest
                .get("/api/auth/login")
                .remoteAddress(new InetSocketAddress(remoteIp, 51234));
        if (xff != null) {
            builder.header("X-Forwarded-For", xff);
        }
        return builder.build();
    }

    @Test
    void forwardedForIsIgnoredWhenPeerIsNotATrustedProxy() {
        String ip = filter("").resolveClientIp(requestFrom("203.0.113.9", "1.2.3.4"));
        assertEquals("203.0.113.9", ip);
    }

    @Test
    void forwardedForIsUsedWhenPeerIsTrusted() {
        String ip = filter("127.0.0.1").resolveClientIp(requestFrom("127.0.0.1", "1.2.3.4, 10.0.0.1"));
        assertEquals("1.2.3.4", ip);
    }

    @Test
    void trustedProxyWithoutHeaderFallsBackToSocketAddress() {
        String ip = filter("127.0.0.1").resolveClientIp(requestFrom("127.0.0.1", null));
        assertEquals("127.0.0.1", ip);
    }

    @Test
    void loginRefreshAndMfaRecoveryConsumeTheSensitiveLimit() {
        RateLimitFilter f = filter("");
        assertTrue(f.isSensitivePath("/api/auth/login"));
        assertTrue(f.isSensitivePath("/api/auth/refresh"));
        assertTrue(f.isSensitivePath("/api/auth/mfa/recovery/request"));
        assertTrue(f.isSensitivePath("/api/auth/mfa/recovery/confirm"));
        assertFalse(f.isSensitivePath("/api/ulds"));
    }
}

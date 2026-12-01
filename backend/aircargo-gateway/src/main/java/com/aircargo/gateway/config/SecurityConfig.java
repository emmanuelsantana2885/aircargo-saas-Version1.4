package com.aircargo.gateway.config;

import com.aircargo.gateway.filter.JwtGatewayFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;
import reactor.core.publisher.Mono;

/**
 * Autorización del borde.
 *
 * <p>Antes esto era {@code anyExchange().permitAll()}: toda la autorización vivía
 * en {@link JwtGatewayFilter} y, si ese filtro se desregistraba, se reordenaba o
 * una ruta nueva se añadía sin pasar por él, la superficie quedaba abierta sin
 * que nada fallara. Ahora la cadena de seguridad exige que el filtro haya marcado
 * el exchange como autenticado ({@link JwtGatewayFilter#AUTH_USER_ID_ATTR}),
 * así que un fallo del filtro degrada a "todo 401" en vez de "todo público".
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        http
            .securityMatcher(ServerWebExchangeMatchers.pathMatchers("/**"))
            .authorizeExchange(exchanges ->
                exchanges
                    .pathMatchers(PublicRoutes.patterns()).permitAll()
                    // Falla cerrado: sin la marca del filtro JWT no hay acceso.
                    .anyExchange().access((authentication, context) ->
                        Mono.just(new AuthorizationDecision(
                            context.getExchange().getAttributes()
                                .containsKey(JwtGatewayFilter.AUTH_USER_ID_ATTR))))
            )
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint(new HttpStatusServerEntryPoint(HttpStatus.UNAUTHORIZED))
                // Denegación con sesión válida = 403, no 401: el cliente no debe
                // intentar refrescar ni mandar al login por un problema de permisos.
                .accessDeniedHandler((exchange, denied) -> {
                    exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                    return exchange.getResponse().setComplete();
                }))
            .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
            .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .cors(httpSecurityCorsConfigurer -> httpSecurityCorsConfigurer.disable());
        return http.build();
    }
}

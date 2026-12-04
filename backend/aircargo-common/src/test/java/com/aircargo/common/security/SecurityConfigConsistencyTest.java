package com.aircargo.common.security;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GUARD DE CONSISTENCIA DE SEGURIDAD (regresión definitiva).
 *
 * Escanea el SecurityConfig de CADA microservicio y falla si alguno no cumple
 * los invariantes acordados. Esto existe porque en producción un servicio
 * respondía 403 (entry point por defecto) ante peticiones sin autenticación
 * mientras los demás devolvían 401 — rompiendo el refresh transparente del
 * frontend. El drift entre configs no volverá a pasar sin que el build falle.
 *
 * Invariantes por servicio (con BD):
 *  I1. HttpStatusEntryPoint(UNAUTHORIZED) — nunca 403 para anónimos.
 *  I2. JwtAuthFilter construido con (jwtUtil, jdbcTemplate) — revocación central.
 * Invariantes load-planning (sin datasource):
 *  I3. JwtAuthFilter(jwtUtil) y SIN entry point de cookie… usa 401 entry point igualmente.
 */
class SecurityConfigConsistencyTest {

    private static final Path BACKEND = resolverBackend();

    /** Funciona tanto si el build corre desde la raíz como desde el módulo. */
    private static Path resolverBackend() {
        for (Path c : List.of(Path.of("..", "backend"), Path.of("backend"), Path.of("..", "..", "backend"))) {
            Path p = c.toAbsolutePath().normalize();
            if (Files.isDirectory(p.resolve("aircargo-common"))) return p;
        }
        throw new IllegalStateException("No se encontró el directorio backend/");
    }

    /** Servicios con datasource: revocación central obligatoria. */
    private static final List<String> WITH_DB = List.of(
            "aircargo-auth-service", "aircargo-flight-service", "aircargo-booking-service",
            "aircargo-mawb-service", "aircargo-warehouse-service", "aircargo-uld-service",
            "aircargo-audit-reports-service", "aircargo-notification-service");

    /** Servicio stateless (sin BD): filtro sin jdbcTemplate pero mismo entry point. */
    private static final String STATELESS = "aircargo-load-planning-service";

    @Test
    void todosLosSecurityConfigsCumplenLosInvariantes() throws IOException {
        List<String> violations = new ArrayList<>();
        int checked = 0;

        try (Stream<Path> modules = Files.list(BACKEND)) {
            for (Path module : modules.filter(Files::isDirectory).toList()) {
                String name = module.getFileName().toString();
                if (!name.startsWith("aircargo-") || name.endsWith("-common")
                        || name.endsWith("gateway") || name.endsWith("feign-clients")) continue;

                Path cfg = findSecurityConfig(module);
                if (cfg == null) { violations.add(name + ": no tiene SecurityConfig"); continue; }
                checked++;
                String src = Files.readString(cfg);

                // I1 — entry point 401 para anónimos (nunca 403)
                boolean epOk = src.contains("HttpStatusEntryPoint")
                        && src.contains("HttpStatus.UNAUTHORIZED");
                if (!epOk) {
                    violations.add(name + ": falta HttpStatusEntryPoint(UNAUTHORIZED) → anónimos reciben 403");
                }
                // I2/I3 — wiring del filtro según tenga o no BD
                if (WITH_DB.contains(name)) {
                    if (!src.contains("new JwtAuthFilter(jwtUtil, jdbcTemplate, redisTemplate)")) {
                        violations.add(name + ": JwtAuthFilter sin (jwtUtil, jdbcTemplate, redisTemplate) → sin revocación central Redis/JDBC");
                    }
                    if (!src.contains("JdbcTemplate jdbcTemplate") || !src.contains("StringRedisTemplate redisTemplate")) {
                        violations.add(name + ": filterChain no inyecta JdbcTemplate + StringRedisTemplate");
                    }
                } else if (name.equals(STATELESS)) {
                    if (!src.contains("new JwtAuthFilter(jwtUtil)")) {
                        violations.add(name + ": estado sin BD debe usar JwtAuthFilter(jwtUtil)");
                    }
                }
                // I4 — nada de CORS permisivo heredado
                if (src.contains("@CrossOrigin")) {
                    violations.add(name + ": @CrossOrigin prohibido (usa SecurityConfig/CORS_ORIGINS)");
                }
            }
        }

        assertTrue(checked >= 9, "Se esperaban ≥9 módulos revisados, encontrados: " + checked);
        assertTrue(violations.isEmpty(),
                "Configuraciones de seguridad desalineadas:\n  - " + String.join("\n  - ", violations));
    }

    /**
     * Guard de contrato ruta↔matcher (auditoría A-01/S-02).
     *
     * <p>En mawb-service los HAWBs no tenían matcher y caían en
     * {@code authenticated()}: cualquier usuario autenticado podía leerlos y
     * mutarlos. Este test recorre los {@code @RequestMapping} de los
     * controladores y exige que la ruta base aparezca en el SecurityConfig, de
     * modo que un controlador nuevo sin permiso rompe el build.
     */
    @Test
    void mawbSecurityConfigCubreCadaControlador() throws IOException {
        Path module = BACKEND.resolve("aircargo-mawb-service");
        Path config = module.resolve("src/main/java/com/aircargo/mawbservice/infrastructure/config/SecurityConfig.java");
        Path controllers = module.resolve("src/main/java/com/aircargo/mawbservice/infrastructure/web");
        assertTrue(Files.exists(config), "No se encontró el SecurityConfig de mawb-service");

        String configSrc = Files.readString(config);
        List<String> missing = new ArrayList<>();
        try (Stream<Path> files = Files.list(controllers)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String src = Files.readString(file);
                for (String line : src.split("\\R")) {
                    int idx = line.indexOf("@RequestMapping(");
                    if (idx < 0) continue;
                    int start = line.indexOf('"', idx);
                    int end = start < 0 ? -1 : line.indexOf('"', start + 1);
                    if (end < 0) continue;
                    String base = line.substring(start + 1, end);
                    // Solo rutas reales de API (excluye plantillas tipo "/{id}").
                    if (!base.startsWith("/api/") || base.contains("{")) continue;
                    if (!configSrc.contains(base)) {
                        missing.add(file.getFileName() + " -> " + base);
                    }
                }
            }
        }

        assertTrue(missing.isEmpty(),
                "Rutas de mawb sin matcher de seguridad (caerían en authenticated()):\n  - "
                        + String.join("\n  - ", missing));
    }

    private Path findSecurityConfig(Path module) throws IOException {
        try (Stream<Path> walk = Files.walk(module)) {
            return walk.filter(p -> p.getFileName().toString().equals("SecurityConfig.java")).findFirst().orElse(null);
        }
    }
}

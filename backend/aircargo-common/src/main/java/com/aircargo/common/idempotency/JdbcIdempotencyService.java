package com.aircargo.common.idempotency;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Idempotencia de escrituras por {@code Idempotency-Key} sobre una tabla del
 * propio servicio (no hay entidad JPA compartida: cada servicio declara su tabla
 * en su migración y aquí solo se usa SQL).
 *
 * <p>Protocolo:
 * <ol>
 *   <li>{@link #replay(String)} — si la clave ya terminó, devuelve la respuesta guardada.</li>
 *   <li>{@link #claim(String, String)} — inserta la clave como “en curso”. El PRIMARY KEY
 *       hace que solo un request concurrente gane; el resto recibe 409.</li>
 *   <li>{@link #complete(String, int, String)} — guarda status + cuerpo.</li>
 *   <li>{@link #release(String)} — si la operación falló, libera la clave para permitir
 *       el reintento con la misma clave.</li>
 * </ol>
 *
 * <p>Sin cabecera {@code Idempotency-Key} no se hace nada: el comportamiento es el de siempre.
 * Las filas de más de siete días se purgan de forma oportunista en cada {@code claim}.
 */
public class JdbcIdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(JdbcIdempotencyService.class);

    /** Solo permite tablas cualificadas por esquema, nunca SQL del llamador. */
    private static final Pattern TABLE = Pattern.compile("^[a-z_][a-z0-9_]*\\.[a-z_][a-z0-9_]*$");

    /** Tope del header: la columna es VARCHAR(120). */
    private static final int MAX_KEY_LENGTH = 120;
    private static final int RETENTION_DAYS = 7;

    private final JdbcTemplate jdbc;
    private final String table;

    public JdbcIdempotencyService(JdbcTemplate jdbc, String table) {
        if (table == null || !TABLE.matcher(table).matches()) {
            throw new IllegalArgumentException("Tabla de idempotencia inválida: " + table);
        }
        this.jdbc = jdbc;
        this.table = table;
    }

    /**
     * Normaliza el header: vacío o solo espacios ⇒ {@code null} (idempotencia desactivada).
     * Recorta a 120 caracteres para no reventar la columna.
     */
    public static String normalize(String header) {
        if (header == null) {
            return null;
        }
        String key = header.trim();
        if (key.isEmpty()) {
            return null;
        }
        return key.length() <= MAX_KEY_LENGTH ? key : key.substring(0, MAX_KEY_LENGTH);
    }

    /** Respuesta ya completada para la clave, si existe. */
    public Optional<StoredResponse> replay(String key) {
        if (key == null) {
            return Optional.empty();
        }
        return jdbc.query(
                "SELECT response_status, response_body FROM " + table
                        + " WHERE idempotency_key = ? AND response_status IS NOT NULL",
                rs -> rs.next()
                        ? Optional.of(new StoredResponse(rs.getInt(1), rs.getString(2)))
                        : Optional.empty(),
                key);
    }

    /**
     * Reserva la clave. Devuelve {@code true} si este request debe ejecutar la operación;
     * {@code false} si otro request la tiene en curso (o ya la completó).
     */
    public boolean claim(String key, String endpoint) {
        if (key == null) {
            return true;
        }
        purgeExpired();
        try {
            int inserted = jdbc.update(
                    "INSERT INTO " + table + " (idempotency_key, endpoint) VALUES (?, ?)"
                            + " ON CONFLICT (idempotency_key) DO NOTHING",
                    key, endpoint);
            return inserted == 1;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    public void complete(String key, int status, String body) {
        if (key == null) {
            return;
        }
        jdbc.update("UPDATE " + table + " SET response_status = ?, response_body = ?"
                + " WHERE idempotency_key = ?", status, body, key);
    }

    /** Libera la clave cuando la operación falló, para que el reintento pueda ejecutarse. */
    public void release(String key) {
        if (key == null) {
            return;
        }
        try {
            jdbc.update("DELETE FROM " + table + " WHERE idempotency_key = ? AND response_status IS NULL",
                    key);
        } catch (RuntimeException e) {
            log.warn("No se pudo liberar la Idempotency-Key {}: {}", key, e.getMessage());
        }
    }

    private void purgeExpired() {
        try {
            jdbc.update("DELETE FROM " + table + " WHERE created_at < now() - interval '"
                    + RETENTION_DAYS + " days'");
        } catch (RuntimeException e) {
            // La purga es higiene, nunca debe romper la operación de negocio.
            log.debug("Purga de idempotencia omitida: {}", e.getMessage());
        }
    }
}

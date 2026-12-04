package com.aircargo.common.schema;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GUARD DE ESQUEMAS (entidad ↔ migración).
 *
 * <p>Existe por una regresión real: las migraciones creaban {@code domain_events}
 * <b>sin calificar el esquema</b>, así que Flyway lo dejaba en {@code public}
 * (su {@code default-schema}), mientras Hibernate valida con
 * {@code hibernate.default_schema=flight|auth|...}. El servicio abortaba al
 * arrancar con {@code Schema-validation: missing table [domain_events]} y
 * {@code start-all.sh} se detenía en el primer servicio que fallaba.
 *
 * <p>El guard reproduce, en tiempo de build y sin base de datos, el cálculo que
 * hace Hibernate: para cada entidad de un servicio con
 * {@code ddl-auto=validate} resuelve el esquema en el que debe vivir y exige
 * que alguna migración cree {@code esquema.tabla}. Cuenta como creación:
 * <ul>
 *   <li>{@code CREATE TABLE esquema.tabla} (calificado),</li>
 *   <li>{@code CREATE TABLE tabla} sin calificar cuando el DDL de Flyway cae en
 *       ese esquema ({@code flyway.default-schema}, {@code flyway.schemas} o el
 *       {@code currentSchema=} del JDBC URL),</li>
 *   <li>{@code ALTER TABLE [public.]tabla SET SCHEMA esquema} (el patrón de
 *       pivot usado en este proyecto).</li>
 * </ul>
 *
 * <p>Las entidades con {@code schema=} explícito (p. ej. la vista de solo
 * lectura {@code flight.flight} que mawb-service mapea) se validan contra las
 * migraciones de <b>todo</b> el reactor, porque la tabla la crea el servicio
 * dueño.
 */
class SchemaEntityConsistencyTest {

    private static final Path BACKEND = resolverBackend();

    /** Servicios con validación de esquema (Hibernate ddl-auto=validate). */
    private static final int MIN_VALIDATED_SERVICES = 7;

    private static final Pattern CREATE_TABLE = Pattern.compile(
            "CREATE\\s+TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?(\"[^\"]+\"|[A-Za-z_][\\w$]*)(?:\\s*\\.\\s*(\"[^\"]+\"|[A-Za-z_][\\w$]*))?",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern ALTER_SET_SCHEMA = Pattern.compile(
            "ALTER\\s+TABLE\\s+(?:ONLY\\s+)?(\"[^\"]+\"|[A-Za-z_][\\w$]*)(?:\\s*\\.\\s*(\"[^\"]+\"|[A-Za-z_][\\w$]*))?\\s+SET\\s+SCHEMA\\s+(\"[^\"]+\"|[A-Za-z_][\\w$]*)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern NAME_ATTR = Pattern.compile("\\bname\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern SCHEMA_ATTR = Pattern.compile("\\bschema\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern CURRENT_SCHEMA = Pattern.compile("currentSchema=([^&]*)");

    /** Referencia a una tabla: esquema + nombre (ya sin comillas). */
    record TableRef(String schema, String table) {
    }

    /** Configuración de esquemas derivada de un application.properties. */
    record ModuleSchemas(String entitySchema, String ddlSchema) {
    }

    @Test
    void cadaEntidadValidadaTieneSuTablaEnElEsquemaQueHibernateValida() throws IOException {
        List<Path> modules = modules();
        Map<String, ModuleSchemas> schemas = new LinkedHashMap<>();
        Map<String, Set<TableRef>> migrationsByModule = new LinkedHashMap<>();
        Map<String, String> ddlAutoByModule = new HashMap<>();

        for (Path module : modules) {
            String name = module.getFileName().toString();
            Map<String, String> props = properties(module);
            ModuleSchemas ms = resolveSchemas(props);
            schemas.put(name, ms);
            ddlAutoByModule.put(name, props.getOrDefault("spring.jpa.hibernate.ddl-auto", ""));
            migrationsByModule.put(name, parseTables(readMigrations(module), ms.ddlSchema()));
        }

        Set<TableRef> wholeReactor = new HashSet<>();
        migrationsByModule.values().forEach(wholeReactor::addAll);

        List<String> violations = new ArrayList<>();
        int validated = 0;

        for (Path module : modules) {
            String name = module.getFileName().toString();
            if (!"validate".equalsIgnoreCase(ddlAutoByModule.get(name))) continue;
            validated++;
            ModuleSchemas ms = schemas.get(name);
            Set<TableRef> local = migrationsByModule.get(name);

            for (TableRef entity : entityTables(module)) {
                String expectedSchema = entity.schema() != null ? entity.schema() : ms.entitySchema();
                // Con schema explícito la tabla puede crearla otro servicio (lecturas cross-service).
                Set<TableRef> index = entity.schema() != null ? wholeReactor : local;
                if (!index.contains(new TableRef(expectedSchema, entity.table()))) {
                    violations.add(name + ": la entidad mapea " + expectedSchema + "." + entity.table()
                            + " pero ninguna migración lo crea (esperado CREATE TABLE " + expectedSchema + "."
                            + entity.table() + " o ALTER TABLE ... SET SCHEMA " + expectedSchema + ")");
                }
            }
        }

        assertTrue(validated >= MIN_VALIDATED_SERVICES,
                "Se esperaban al menos " + MIN_VALIDATED_SERVICES + " servicios con ddl-auto=validate, "
                        + "encontrados: " + validated + " (¿se cambió la configuración de arranque?)");

        assertTrue(violations.isEmpty(),
                "Entidades sin tabla en el esquema que Hibernate valida. Esto aborta el arranque con "
                        + "\"Schema-validation: missing table\" y detiene start-all.sh:\n  - "
                        + String.join("\n  - ", violations));
    }

    /**
     * Verifica el parser con SQL sintético: calificado, sin calificar y el pivot
     * con {@code ALTER ... SET SCHEMA} (el patrón que usa el proyecto).
     */
    @Test
    void parserReconoceCreacionesCalificadasSinCalificarYPivotes() {
        String sql = """
                CREATE TABLE IF NOT EXISTS "flight"."airline" (id uuid primary key);
                CREATE TABLE IF NOT EXISTS domain_events (id uuid primary key);
                ALTER TABLE public.mawb SET SCHEMA mawb;
                ALTER TABLE public."uld" SET SCHEMA uld;
                """;
        Set<TableRef> parsed = parseTables(sql, "public");

        assertTrue(parsed.contains(new TableRef("flight", "airline")), "CREATE calificado no detectado");
        assertTrue(parsed.contains(new TableRef("public", "domain_events")), "CREATE sin calificar no detectado");
        assertTrue(parsed.contains(new TableRef("mawb", "mawb")), "ALTER ... SET SCHEMA no detectado");
        assertTrue(parsed.contains(new TableRef("uld", "uld")), "ALTER ... SET SCHEMA entre comillas no detectado");
    }

    // ------------------------------------------------------------------

    /** Funciona tanto si el build corre desde la raíz como desde el módulo. */
    private static Path resolverBackend() {
        for (Path candidate : List.of(Path.of("..", "backend"), Path.of("backend"), Path.of("..", "..", "backend"))) {
            Path path = candidate.toAbsolutePath().normalize();
            if (Files.isDirectory(path.resolve("aircargo-common"))) return path;
        }
        throw new IllegalStateException("No se encontró el directorio backend/");
    }

    private static List<Path> modules() throws IOException {
        try (Stream<Path> stream = Files.list(BACKEND)) {
            return stream
                    .filter(Files::isDirectory)
                    .filter(p -> {
                        String n = p.getFileName().toString();
                        return n.startsWith("aircargo-") && n.endsWith("-service");
                    })
                    .sorted()
                    .toList();
        }
    }

    private static Map<String, String> properties(Path module) throws IOException {
        Path file = module.resolve("src/main/resources/application.properties");
        Map<String, String> map = new HashMap<>();
        if (!Files.exists(file)) return map;
        for (String line : Files.readAllLines(file)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) continue;
            int eq = trimmed.indexOf('=');
            if (eq < 0) continue;
            map.put(trimmed.substring(0, eq).trim(), trimmed.substring(eq + 1).trim());
        }
        return map;
    }

    /** Esquema que Hibernate valida y esquema donde caen los CREATE sin calificar. */
    private static ModuleSchemas resolveSchemas(Map<String, String> props) {
        String jpaDefault = blankToNull(props.get("spring.jpa.properties.hibernate.default_schema"));
        String flywayDefault = blankToNull(props.get("spring.flyway.default-schema"));
        String flywaySchemas = blankToNull(props.get("spring.flyway.schemas"));
        String flywayFirst = flywaySchemas == null ? null : blankToNull(flywaySchemas.split(",")[0]);

        String currentSchema = null;
        Matcher cs = CURRENT_SCHEMA.matcher(props.getOrDefault("spring.datasource.url", ""));
        if (cs.find()) currentSchema = blankToNull(cs.group(1).split(",")[0]);

        String ddlSchema = firstNonNull(flywayDefault, flywayFirst, currentSchema, "public");
        String entitySchema = firstNonNull(jpaDefault, currentSchema, ddlSchema);
        return new ModuleSchemas(entitySchema, ddlSchema);
    }

    private static String readMigrations(Path module) throws IOException {
        Path dir = module.resolve("src/main/resources/db/migration");
        if (!Files.isDirectory(dir)) return "";
        StringBuilder sql = new StringBuilder();
        try (Stream<Path> stream = Files.list(dir)) {
            for (Path file : stream.filter(p -> p.toString().endsWith(".sql")).sorted().toList()) {
                sql.append(Files.readString(file)).append('\n');
            }
        }
        // Los comentarios pueden contener DDL de ejemplo; se eliminan antes de parsear.
        return sql.toString().replaceAll("--[^\\n]*", "");
    }

    static Set<TableRef> parseTables(String sql, String ddlSchema) {
        Set<TableRef> tables = new HashSet<>();

        Matcher create = CREATE_TABLE.matcher(sql);
        while (create.find()) {
            String first = unquote(create.group(1));
            String second = create.group(2);
            if (second != null) {
                tables.add(new TableRef(first, unquote(second)));
            } else {
                tables.add(new TableRef(ddlSchema, first));
            }
        }

        Matcher alter = ALTER_SET_SCHEMA.matcher(sql);
        while (alter.find()) {
            String first = unquote(alter.group(1));
            String second = alter.group(2);
            String target = unquote(alter.group(3));
            tables.add(new TableRef(target, second != null ? unquote(second) : first));
        }

        return tables;
    }

    /** Entidades JPA del módulo con su esquema explícito (o null si no lo declara). */
    private static List<TableRef> entityTables(Path module) throws IOException {
        Path sources = module.resolve("src/main/java");
        List<TableRef> entities = new ArrayList<>();
        if (!Files.isDirectory(sources)) return entities;

        List<Path> files;
        try (Stream<Path> stream = Files.walk(sources)) {
            files = stream.filter(p -> p.toString().endsWith(".java")).toList();
        }
        for (Path file : files) {
            String source = Files.readString(file);
            if (!source.contains("@Table")) continue;
            for (String body : tableAnnotationBodies(source)) {
                Matcher name = NAME_ATTR.matcher(body);
                if (!name.find()) continue;
                Matcher schema = SCHEMA_ATTR.matcher(body);
                entities.add(new TableRef(schema.find() ? schema.group(1) : null, name.group(1)));
            }
        }
        return entities;
    }

    /** Cuerpos de las anotaciones {@code @Table(...)} respetando paréntesis y strings. */
    private static List<String> tableAnnotationBodies(String source) {
        List<String> bodies = new ArrayList<>();
        int from = 0;
        while (true) {
            int at = source.indexOf("@Table", from);
            if (at < 0) break;
            int open = source.indexOf('(', at);
            if (open < 0) {
                from = at + 6;
                continue;
            }
            int depth = 0;
            boolean inString = false;
            boolean escaped = false;
            int i = open;
            for (; i < source.length(); i++) {
                char c = source.charAt(i);
                if (inString) {
                    if (escaped) escaped = false;
                    else if (c == '\\') escaped = true;
                    else if (c == '"') inString = false;
                    continue;
                }
                if (c == '"') inString = true;
                else if (c == '(') depth++;
                else if (c == ')') {
                    depth--;
                    if (depth == 0) break;
                }
            }
            bodies.add(source.substring(open + 1, Math.min(i, source.length())));
            from = Math.max(i, at + 6);
        }
        return bodies;
    }

    private static String unquote(String identifier) {
        return identifier.replace("\"", "").trim();
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String firstNonNull(String... values) {
        for (String value : values) {
            if (value != null) return value;
        }
        return "public";
    }
}

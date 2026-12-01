# Auditoría de Debilidades — Aircargo SaaS (Version 1.4)

> Auditoría técnica del repositorio `aircargo-saas-Version1.4`.
> Enfoque: ingeniería rigurosa y burocrática — cada hallazgo con evidencia `archivo:línea`,
> severidad y corrección concreta. Sin adornos.

- **Fecha:** 13 de noviembre de 2026
- **Alcance:** `backend/` (12 módulos Spring Boot/Java 21), `frontend/` (Vue 3 + Vite), `deploy/`, `docker/`, `k8s/`, `database/`, `frontend/scripts/`, higiene del repositorio.
- **Método:** lectura directa de código, conteos con `grep`/`git ls-files`, comparación cruzada de las 10 configuraciones de seguridad, revisión de los 3 scripts de verificación del frontend y de las 3 configuraciones nginx.
- **Fuera de alcance:** pentest dinámico, análisis de rendimiento bajo carga, revisión legal (ver `Documents/REVISION-PRIVACIDAD-LEGAL.md`).

## Escala de severidad

| Nivel | Significado |
|-------|-------------|
| **Crítica** | Permite acceso o acción no autorizada, o anula un control de seguridad completo. |
| **Alta** | Degrada materialmente la seguridad/consistencia o puede producir pérdida/incorrección de datos. |
| **Media** | Deuda técnica con impacto operativo o de mantenibilidad; riesgo latente. |
| **Baja** | Higiene, consistencia o mejoras menores. |

---

## Resumen ejecutivo

El sistema está bien estructurado a nivel de microservicios y el modelo de permisos por código
(`Permissions` + claim JWT) es sólido. Sin embargo, la **capa de borde (gateway) no autoriza nada**
y varias configuraciones de seguridad de servicio tienen **huecos de matcher** y **desviaciones por
copia-pega**. Estos son los hallazgos que requieren acción antes de considerar el sistema listo
para producción endurecida.

| ID | Severidad | Hallazgo | Evidencia |
|----|-----------|----------|-----------|
| S-01 | **Crítica** | El gateway permite **todas** las peticiones (`.anyExchange().permitAll()`) y **no ejecuta** ningún filtro JWT; `PUBLIC_PATHS` es config muerta | `aircargo-gateway/.../config/SecurityConfig.java:30-31` |
| S-02 | **Crítica** | mawb-service no tiene matchers para `/api/hawbs/**`, `/api/tracking/**` ni `GET /api/label-templates/**`: cualquier usuario autenticado lee/escribe HAWBs y tracking | `aircargo-mawb-service/.../config/SecurityConfig.java:32-52` |
| S-03 | **Alta** | 4 servicios exponen un `testFilterChain` con `anyRequest().permitAll()`, gated solo por `@Profile("test")` | audit-reports `:47-57`, load-planning `:54-60`, notification `:47-54`, uld `:~52-60` |
| S-04 | **Alta** | load-planning construye `JwtAuthFilter(jwtUtil)` **single-arg** ⇒ sin comprobación de revocación Redis por request | `aircargo-load-planning-service/.../config/SecurityConfig.java:42` |
| S-05 | **Alta** | Deriva de configuración entre las 10 `SecurityConfig` (CORS, csrf, `@Profile`, `HttpStatusEntryPoint`) | ver Anexo A |
| S-06 | **Alta** | booking-service: `GET /api/**` → `CAN_READ_BOOKING` (matcher global que tapa el resto de GET) | `aircargo-booking-service/.../config/SecurityConfig.java` |
| C-01 | **Alta** | `MawbServiceImpl.getAll` ignora el filtro `status` salvo que venga `airlineId` | `aircargo-mawb-service/.../service/MawbServiceImpl.java:~47-70` |
| D-01 | **Alta** | `pdfbox 2.0.24` (2021, EOL) y `springdoc-openapi 2.6.0` hardcodeado | `backend/pom.xml:47,88-90,98-100` |
| D-03 | **Alta** | Sin plugin OWASP dependency-check; `dependency-check-suppression.xml` huérfano | `backend/pom.xml`, `backend/dependency-check-suppression.xml` |
| N-05 | **Alta** | `nginx.conf` y `deploy/ec2/nginx-aircargo.conf` tienen los bloques TLS **comentados** (solo HTTP) | `frontend/nginx.conf:20-24,89-102`, `deploy/ec2/nginx-aircargo.conf` |
| F-01 | **Media** | Componentes-dios: `WarehouseReceiptsView.vue` 4881 líneas / 21 `computed`; `MawbsView.vue` 1921 / 28 `computed` | conteo `grep -c` |
| T-01 | **Media** | Cobertura de tests baja (~38 archivos `*Test.java` para 401 `.java`); aserciones débiles | ver §6 |

> **Lo que está bien** (no requiere acción): debug logging limpio (`System.out`/`console.log` = 0),
> sin referencias colgantes a los archivos borrados (`uldLabel.js`, `UldLabelGeneratorModal.vue`),
> `.env` con permisos `600` y fuera de git, revocación de refresh tokens con detección de reuso
> (`AuthSessionService`), y el pipeline de verificación del frontend (3 scripts en `lint`/`build`).

---

## 1. Seguridad y RBAC

### S-01 — Crítica — El gateway no autoriza ni valida JWT

**Evidencia:** `backend/aircargo-gateway/src/main/java/com/aircargo/gateway/config/SecurityConfig.java:30-31`

```java
.pathMatchers(PUBLIC_PATHS).permitAll()
.anyExchange().permitAll()   // ← todo pasa
```

- El `securityMatcher(pathMatchers("/**"))` (`:27`) hace que la cadena cubra todo.
- `PUBLIC_PATHS` (`:12-22`) declara rutas públicas, pero al permitir **todo** el bloque es **config
  muerta**: no distingue autenticado de anónimo.
- `httpBasic`/`formLogin`/`csrf`/`cors` están deshabilitados (`:33-36`) y **no hay filtro JWT en la
  cadena** (solo existe `JwtGatewayFilter`, aplicado fuera de Spring Security o no aplicado).
- Consecuencia: el borde no es una línea de defensa. La única protección real es la de cada
  microservicio. Un error de configuración en *un* servicio se convierte en exposición directa.

**Corrección:** mover la autorización del gateway a `authorizeExchange` real (o registrar el
`JwtGatewayFilter` dentro de la cadena) con `anyExchange().authenticated()` y lista explícita de
públicos; **no** dejar `permitAll()` global. Añadir test de contrato en el gateway que falle si
`anyExchange().permitAll()` reaparece (patrón `SecurityConfigConsistencyTest` ya usado en otros
módulos).

---

### S-02 — Crítica — mawb-service: HAWBs, tracking y lectura de plantillas sin matcher

**Evidencia:** `backend/aircargo-mawb-service/src/main/java/com/aircargo/mawbservice/config/SecurityConfig.java:32-52`

Matchers presentes: compliance writes (`:32-34`), label-templates writes (`:39-41`),
`GET /api/mawbs/**` → `CAN_READ_MAWB` (`:40`), ma wb docs (`:41-42`), MAWB writes (`:43-46`).
Luego `/api/**` authenticated (`:47`) y `.anyRequest().authenticated()` (`:48`).

**Falta:**
- `/api/hawbs/**` → **sin matcher de permiso**. Cualquier usuario autenticado (incluido
  `READ_ONLY` en escritura) puede crear/editar/borrar HAWBs.
- `/api/tracking/**` → sin matcher.
- `GET /api/label-templates/**` → sin matcher de lectura, aunque el frontend lo consume
  (`frontend/src/api/labels.js:…`). Solo queda "autenticado".

**Corrección:** añadir matchers explícitos con `CAN_READ_HAWB`/`CAN_MANAGE_HAWB`,
`CAN_READ_TRACKING`/`CAN_MANAGE_TRACKING` y `CAN_READ_LABEL_TEMPLATE` para el GET. Auditar que cada
ruta expuesta en `RouteConfig` tenga su matcher (ver §2, A-01).

---

### S-03 — Alta — `testFilterChain` con `permitAll()` en 4 servicios

**Evidencia:**
- `aircargo-audit-reports-service/.../config/SecurityConfig.java:47-57`
- `aircargo-load-planning-service/.../config/SecurityConfig.java:54-60`
- `aircargo-notification-service/.../config/SecurityConfig.java:47-54`
- `aircargo-uld-service/.../config/SecurityConfig.java:~52-60`

Cada uno define una cadena alternativa con `.anyRequest().permitAll()` bajo `@Profile("test")`. Es
copia-pega de un bypass total de autenticación. El riesgo es que cualquier activación accidental del
perfil `test` en un entorno real **desactiva toda la seguridad del servicio**.

**Corrección:** centralizar el bypass en `aircargo-common` (un único `@Profile("test")` bean
compartido), o mejor: no exponer una cadena `permitAll` y usar `@WithMockUser`/`MockMvc` con la
cadena real en tests. Añadir guard en CI que falle si aparece `anyRequest().permitAll()` fuera de
`src/test`.

---

### S-04 — Alta — load-planning sin revocación por request

**Evidencia:** `backend/aircargo-load-planning-service/.../config/SecurityConfig.java:42`

```java
new JwtAuthFilter(jwtUtil)   // 1 argumento
```

El resto de servicios usa la variante de **3 argumentos** que consulta la revocación
(`tokens_valid_from` / snapshot Redis). load-planning, al ser stateless, quedó con la variante
débil: un token revocado (por bloqueo, reset de password, MFA o cierre de navegador) **sigue siendo
aceptado** en este servicio hasta su expiración natural.

**Corrección:** inyectar el `JdbcTemplate`/cliente de revocación (o al menos el snapshot Redis) en
load-planning y usar la variante de 3 argumentos; si se decide que es stateless por diseño,
documentarlo como excepción explícita con riesgo y TTL máximo, y añadir el check en el gateway
(cuando S-01 se corrija, esta ventana desaparece).

---

### S-05 — Alta — Deriva de configuración entre las 10 `SecurityConfig`

Resumen (detalle completo en Anexo A):

| Dimensión | Servicios | Inconsistencia |
|-----------|-----------|----------------|
| `@Profile("!test")` | mawb(55), flight(46), booking(61), warehouse(66), auth(61) | **A nivel de clase** |
| `@Profile("!test")` | uld(73), load-planning(69), notification(68), audit-reports(71) | **A nivel de bean** |
| `@Profile("!test")` | gateway | **Ausente** |
| CORS | mawb(26), flight(26), auth(31) | `cors(withDefaults())` |
| CORS | uld(30), booking(27), warehouse(30), load-planning, notification, audit-reports | `corsConfigurationSource()` propio |
| Orígenes CORS | booking | `setAllowedOriginPatterns(List.of(origins.split(",")))` **sin `trim`** |
| Orígenes CORS | load-planning/notification/audit-reports | `setAllowedOrigins(List.of(corsOrigins.split("\\s*,\\s*")))` |
| csrf | auth(32), flight(27), mawb, uld(31), warehouse(31) | method-ref |
| csrf | resto | lambda |
| `@EnableMethodSecurity` | solo auth(22) | — |
| `/error`, `/api-docs`, `/swagger-ui` públicos | solo booking(41) | Swagger puede fallar en otros |

**Corrección:** extraer una plantilla compartida en `aircargo-common` (ya existe el patrón
`SecurityConfigTemplates` según `AGENTS.md`) y hacer que las 10 configuraciones la consuman; añadir
`SecurityConfigConsistencyTest` que valide cada dimensión. El `split(",")` sin `trim` de booking
rompe orígenes con espacio tras la coma.

---

### S-06 — Alta — booking: matcher global de lectura

**Evidencia:** `backend/aircargo-booking-service/.../config/SecurityConfig.java` — `GET /api/**` →
`CAN_READ_BOOKING`; no hay matcher de POST ni DELETE.

Efecto: la primera regla de lectura aplica a **cualquier** GET del servicio, presente y **futuro**.
Un endpoint nuevo de otro dominio (`/api/xyz`) hereda `CAN_READ_BOOKING` sin que nadie lo note.
Además no hay matcher de escritura explícito (POST/DELETE caen en `authenticated`).

**Corrección:** matchers por ruta concreta, no comodín `/api/**`; matcher explícito de POST/DELETE.

---

### S-07 — Media — warehouse usa el rol literal `"SUPER_USER"`

**Evidencia:** `backend/aircargo-warehouse-service/.../config/SecurityConfig.java`

Es el único servicio que autoriza por nombre de rol en lugar de por código `CAN_*`. Rompe la
uniformidad del modelo de permisos y se degrada mal si se renombra el rol.

**Corrección:** cambiar a los códigos de `Permissions` correspondientes.

---

### S-08 — Media — flight: sin matcher de escritura para `aircraft-types`

**Evidencia:** `backend/aircargo-flight-service/.../config/SecurityConfig.java:29-41`

Los writes de vuelo exigen `hasAnyAuthority(CAN_CREATE_FLIGHT, CAN_UPDATE_FLIGHT,
CAN_DELETE_FLIGHT)`, pero `/api/aircraft-types/**` no tiene matcher de escritura (queda
`authenticated`).

**Corrección:** añadir matcher de escritura para aircraft-types y unificar el uso de códigos.

---

### S-09 — Media — `@EnableMethodSecurity` solo en auth

**Evidencia:** `aircargo-auth-service/.../config/SecurityConfig.java:22`

Si algún servicio usa `@PreAuthorize` en el futuro, no se aplicará. Estado actual: no rompe nada,
pero es un trampa latente.

**Corrección:** añadirlo de forma uniforme o documentar explícitamente que se autoriza solo por
matcher de URL.

---

### S-10 — Media — Fuga de `e.getMessage()` al cliente

**Evidencia:** `backend/aircargo-mawb-service/.../controller/MawbController.java:87-112` (catch-all
que devuelve `e.getMessage()` con 500).

Expone detalles internos (SQL, rutas, mensajes de JPA) y dificulta el diagnóstico controlado.

**Corrección:** usar `GlobalExceptionHandler` (ya existe en `aircargo-common`) y devolver un mensaje
genérico + `traceId`; loguear el detalle en servidor.

---

## 2. Arquitectura

### A-01 — Media — Rutas definidas en código, no en configuración

**Evidencia:** `backend/aircargo-gateway/src/main/java/com/aircargo/gateway/config/RouteConfig.java`
(167 líneas, 9 rutas + circuit breaker + retry).

Ventajas (tipado, pruebas). Riesgo: la tabla de rutas y la tabla de matchers de cada servicio son
**dos fuentes de verdad** que deben mantenerse sincronizadas a mano; hoy no hay test que verifique
que cada ruta del gateway tenga un matcher de permiso en el servicio destino.

**Corrección:** test de contrato que, para cada ruta del `RouteConfig`, compruebe que el servicio
destino define un matcher (o documentar la excepción). Esto habría detectado S-02.

### A-02 — Media — Ruta/dominio desalineado

**Evidencia:** `RouteConfig.java`
- `/api/tracking/**`, `/api/compliance/**`, `/api/label-templates/**` → **mawb-service**.
- `/api/cargo/flights/**` → **load-planning**, mientras `/api/cargo/mawbs|hawbs/**` → mawb.

Un desarrollador nuevo no puede inferir el dueño de un endpoint por su prefijo; `/api/cargo/flights`
en load-planning es especialmente confuso.

**Corrección:** documentar la tabla ruta→servicio en un único lugar (generada desde `RouteConfig`) y
renombrar los prefijos ambiguos cuando sea barato.

### A-03 — Media — Configuración de seguridad duplicada ×10

Diez `SecurityConfig` con casi la misma estructura; la deriva de S-05 es el síntoma. Cada
actualización (un nuevo código de permiso, un cambio de cabecera CORS) hay que replicarla 10 veces.

**Corrección:** plantilla común + tests de consistencia (ver S-05).

### A-04 — Baja — Catálogo de permisos estático

**Evidencia:** `backend/aircargo-auth-service/.../config/RolePermissionCatalog.java` (178 líneas),
`backend/aircargo-common/.../auth/Permissions.java` (114 líneas, ~51 códigos).

Decisión deliberada (sin tablas de permisos, según `AGENTS.md`). Documentar que cualquier cambio de
RBAC requiere despliegue del auth-service y que el claim JWT solo se refresca al renovar token.

---

## 3. Calidad de código

### C-01 — Alta — `status` ignorado salvo que venga `airlineId` (mawb)

**Evidencia:** `backend/aircargo-mawb-service/.../service/MawbServiceImpl.java:~47-70`

Ramas de `getAll`: airline+flight+status, airline+flight, airline+status, airline, flight, `findAll`.
**No existe** la rama `status` sola ni `flightId`+`status`. Un cliente que pida "MAWBs en estado
`RECEIVED`" obtiene **todas** las MAWBs.

**Corrección:** reescribir con `Specification`/criterios acumulativos (cada filtro opcional e
independiente), o añadir las ramas faltantes. Añadir test para `status` solo y `flight+status`.

### C-02 — Media — Orden paginado por PK UUID

**Evidencia:** `MawbServiceImpl.java:69-70` → `PageRequest.of(page, size, Sort.by(DESC, "id"))`.

`id` es UUID aleatorio: el "orden descendente" no es cronológico ni estable entre consultas; el
usuario ve páginas sin orden significativo.

**Corrección:** ordenar por `createdAt` (u otro campo temporal/negocio) y desempatar por `id`.

### C-03 — Media — Asimetría de caché

**Evidencia:** `MawbServiceImpl.java:92-95` — `@Cacheable("mawbs")` solo en `getById`; `getAll` no
cachea. Si se cachea, invalidar en todas las mutaciones (incluidos `updateStatus`,
`updateSupportingDocs`), no solo en create/update/delete.

**Corrección:** política de caché explícita y uniforme por servicio; verificar `@CacheEvict` en
*todas* las rutas de escritura.

### C-04 — Media — Llamadas de auditoría escritas a mano por endpoint

**Evidencia:** controllers de mawb/flight/booking/warehouse/uld; cada endpoint construye su
`AuditService.log(...)` con strings manuales.

Riesgo: un endpoint nuevo se olvida de auditar; los nombres de acción derivan (`CREATE` vs
`USER_CREATED` vs `UPDATE`). `AGENTS.md` ya documenta el intento de estandarizar acciones.

**Corrección:** aspecto/AOP sobre anotación `@Audited(action, entityType)` o filtro común, para que
la auditoría sea estructural y no discrecional.

### C-05 — Media — Fallbacks Feign silenciosos

**Evidencia:** `backend/aircargo-feign-clients/.../fallback/MawbClientFallbackFactory.java` (97
líneas) devuelve `null`/`emptyList()` y solo `log.warn`.

Un fallo del servicio remoto se degrada a "sin datos" en lugar de error visible. Ej. un recibo sin
desglose de HAWBs porque el lookup devolvió `emptyList()`.

**Corrección:** distinguir "no encontrado" (404 legítimo) de "servicio caído" (5xx/timeout) y
propagar este último; añadir métrica/contador de fallbacks.

### C-06 — Media — Redis fail-open

**Evidencia:** `backend/aircargo-auth-service/.../service/UserStateRedisService.java` (63 líneas).

Si Redis falla, las operaciones de publicación/evicción se tragan el error (fail-open): el estado de
revocación puede quedar desincronizado temporalmente entre auth y el resto de servicios.

**Corrección:** métrica + alerta en fallo; fallback explícito a la comprobación por BD.

### C-07 — Media — Guard de revocación solo hace `log.warn`

**Evidencia:** `backend/aircargo-auth-service/.../service/SessionRevocationGuard.java` (44 líneas,
`@Scheduled(fixedRate = 60_000)`).

Un fallo al revocar sesiones obsoletas se loguea y se pierde; no hay reintento ni métrica, y las
sesiones muertas siguen vivas hasta el siguiente ciclo (o indefinidamente si el error persiste).

**Corrección:** reintento con backoff, métrica de sesiones revocadas/fallidas y alerta.

### C-08 — Baja — TODO residuales

**Evidencia:** `backend/aircargo-auth-service/.../service/TokenRevocationService.java:17`;
`.../command/LoginCommandHandler.java:148` (MFA obligatorio). El resto de coincidencias
TODO/FIXME/HACK son prosa en Javadoc en español.

**Corrección:** convertir los TODO reales en issues; limpiar la prosa.

---

## 4. Frontend

### F-01 — Media — Componentes-dios

| Archivo | Líneas | `computed(` | líneas ref/watch/function |
|---------|--------|-------------|---------------------------|
| `frontend/src/views/WarehouseReceiptsView.vue` | 4881 | 21 | 197 |
| `frontend/src/views/SettingsView.vue` | 2259 | 6 | 126 |
| `frontend/src/views/UldsView.vue` | 1973 | 13 | 108 |
| `frontend/src/views/MawbsView.vue` | 1921 | 28 | 89 |
| `frontend/src/components/UldLabelEditor.vue` | 1580 | 22 | 104 |

`WarehouseReceiptsView.vue` concentra el flujo de recepción completo en un solo SFC; además contiene
constantes (`MAX_DOC_CHARS`, `MAX_EVIDENCE_DOCS`) que deben mantenerse sincronizadas con
`client_max_body_size` de nginx (acoplamiento oculto frontend↔infra).

**Corrección:** extraer composables por dominio (`useReceiptPieces`, `useReceiptEvidence`,
`useReceiptCalc`), y mover los límites compartidos a configuración inyectada.

### F-02 — Media — Defectos en los scripts de verificación

Estos scripts son el único "test estático" del frontend; sus puntos ciegos dejan pasar errores
reales.

**`frontend/scripts/audit-contrast.mjs` (287 líneas)**
- `--strict` es **no-op**: `large ? 3 : strict ? 4.5 : 4.5` — ambas ramas devuelven 4.5.
- `rgb()` con comas legado no se reconoce (solo sintaxis moderna).
- Hex de 8 dígitos no se maneja; `#rgb` se pasa a un parser de 6 dígitos.
- `tplOffset` hardcodeado a 0 ⇒ las líneas reportadas pueden no corresponder.

**`frontend/scripts/check-i18n-keys.mjs` (103 líneas)**
- Solo detecta `t('x.y')`; **no** detecta `$t(` ni `i18n.global.t(`.
- Filtra por primera letra minúscula ⇒ claves que empiezan en mayúscula/dígito se escapan.
- No comprueba claves **sin usar**.
- No reporta la línea del SFC, dificultando la corrección.
- El regex de `PUBLIC_TITLES` en `router/index.js` exige literal `\n}` (frágil al formatear).

**`frontend/scripts/check-sfc-refs.mjs` (740 líneas)**
- `stripStrings` (72-104) **no** entiende `${...}` dentro de template literals ⇒ referencias dentro
  de interpolación pueden evaluarse mal (punto ciego).
- `lineOf` (607-612) es aproximado (offset sobre contenido, no sobre el archivo real en todos los
  casos).
- Casos documentados: un **falso negativo real** (`CameraCapture.vue`: `t` tapado por un
  `forEach(t => t.stop())` anidado → `_ctx.t is not a function`) y falsos positivos
  (`ExportsView.vue`, `WarehouseReceiptsView.vue`) que obligan a mantener excepciones.
- `extractDefinitions` (263-435) mantiene dos conjuntos disjuntos (`topLevel`/`lenient`), lo que
  hace la detección difícil de razonar.

**Corrección:** añadir `--strict` funcional y un test del propio script; resolver `${}` en
`stripStrings`; unificar la resolución de nombres; y añadir al pipeline un chequeo de claves *sin
usar*.

---

## 5. Dependencias

**Evidencia:** `backend/pom.xml` (131 líneas) — grep de versiones confirmado.

| ID | Severidad | Hallazgo | Línea |
|----|-----------|----------|-------|
| D-01 | **Alta** | `pdfbox 2.0.24` (2021, rama EOL; la 3.x es la soportada) | `:47`, `:88-90` |
| D-02 | Media | `springdoc-openapi-starter-webmvc-ui` **2.6.0 hardcodeado** (no gestionado por BOM) | `:98-100` |
| D-03 | **Alta** | **Sin** `dependency-check-maven`; `dependency-check-suppression.xml` huérfano (todas las supresiones comentadas) | `pom.xml` (0 hits), `dependency-check-suppression.xml` (72 líneas) |

- Spring Boot parent `3.3.0` (`:11`), proyecto `1.2.0-SNAPSHOT` (`:17`), Java `21` (`:38`), Spring
  Cloud `2023.0.3`.
- `pdfbox 2.0.24` procesa PDFs de usuario (recibos/etiquetas) ⇒ superficie sensible.
- Sin OWASP dependency-check en el build no hay escaneo automatizado de CVEs en dependencias.

**Corrección:** subir `pdfbox` a 3.x (o última 2.0.x parcheada) y `springdoc` a una versión
gestionada por BOM; añadir el plugin `dependency-check-maven` con umbral `failBuildOnCVSS` y
restaurar un archivo de supresiones **con entradas reales** (o eliminarlo si no se usa).

---

## 6. Pruebas

### T-01 — Media — Cobertura y proporción bajas

- **401** archivos `.java` en backend vs **38** `*Test.java` (~10%).
- No hay tests para rutas de documentos/PDF, filtros de `getAll`, ni la mayoría de controllers.
- No hay tests de contrato gateway↔servicios (habrían detectado S-02).

**Corrección:** objetivo mínimo por módulo crítico (auth, mawb, warehouse, uld); tests de contrato
de rutas; tests de los *scripts* del frontend.

### T-02 — Media — Aserción débil

**Evidencia:** `backend/aircargo-mawb-service/src/test/java/com/aircargo/mawbservice/service/MawbServiceImplTest.java:109-119`
— el test `updateStatus_doesNotPublish_whenStatusUnchanged` **no verifica** que
`rabbitTemplate.convertAndSend` no se llamó (`never()`); solo comprueba el estado.

**Corrección:** `verify(rabbitTemplate, never()).convertAndSend(...)`.

### T-03 — Media — Rutas sin cobertura

`updateSupportingDocs`, `getSupportingDocsPdf`, `getAll` con filtros, y el flujo de HAWB→MAWB del
scanner no tienen tests dedicados (según el propio historial de `AGENTS.md`).

**Corrección:** añadir tests de servicio con H2 y de contrato Feign; cubrir los filtros de C-01.

---

## 7. Despliegue / nginx

**Evidencia:** `frontend/nginx.conf` (102 líneas), `deploy/ec2/nginx-aircargo.conf` (90),
`deploy/hf/spaces/nginx.conf` (53).

| ID | Severidad | Hallazgo |
|----|-----------|----------|
| N-01 | Media | **CSP distinta** por entorno: `frame-ancestors 'none'` vs allowlist de HF. |
| N-02 | Media | `X-Frame-Options DENY` (local/ec2) vs `SAMEORIGIN` (HF). |
| N-03 | Media | Timeouts: 120 s (local) vs **1500 s** (HF). |
| N-04 | Media | `proxy_pass` con/sin barra final ⇒ reescritura de path inconsistente. |
| N-05 | **Alta** | Bloques TLS **comentados**: `frontend/nginx.conf:20-24,89-102` y `deploy/ec2/nginx-aircargo.conf` (todo el `:443`). Solo HTTP en producción. |
| N-06 | Baja | Sin `include` compartido: cada entorno duplica cabeceras y `location`. |

Además, `frontend/nginx.conf` usa `client_max_body_size 25m`, acoplado a `MAX_DOC_CHARS` /
`MAX_EVIDENCE_DOCS` del frontend (F-01).

**Corrección:** extraer un `security-headers.conf` + `proxy-common.conf` compartidos; habilitar TLS
con el certificado real en EC2 (o terminar TLS en un ALB/Cloudflare) y eliminar los placeholders
`<DOMAIN>`; unificar CSP/X-Frame-Options/timeouts por política y documentar la excepción de HF.

---

## 8. Higiene del repositorio

### R-01 — Media — Binarios `.xlsx` versionados

**Evidencia:** `git ls-files | grep -iE '\.(xlsx|dump)$'` → **6 archivos**:
`Aircargo_Mobile_App_Plan.xlsx`, `Documents/PLAN-VERSION-RESPONSIVA-KMP-10-SEMANAS.xlsx`,
`GENERATED_RECIBO.xlsx`, `HAWB_Scan_Analysis.xlsx`, `REFERENCE_RECIBO.xlsx`,
`backend/aircargo-warehouse-service/src/main/resources/templates/dock-receipt-template.xlsx`.

Solo el **template** es legítimo (lo usa `ReceiptExportService`). El resto son artefactos de
trabajo/análisis. (Nota: `REFERENCE_RECIBO.xlsx` sí está trackeado, contradiciendo la creencia
previa.)

### R-02 — Baja — `.gitignore` incompleto y con basura

**Evidencia:** `.gitignore` contiene entradas literalmente inválidas: `frontend/--force` y `~/`.
Faltan `*.xlsx` (excepto el template), `*.dump` y `*.tmp`.

### R-03 — Informativo — `.env`

`.env` en la raíz con secretos reales, permisos `600`, **no** trackeado. Correcto; solo asegurarse
de que nunca se añada accidentalmente (`git check-ignore .env` debe devolver `.env`).

**Corrección:** `git rm --cached` de los xlsx de trabajo, añadir patrones a `.gitignore`, limpiar las
entradas basura y documentar el template como excepción explícita (`!backend/.../dock-receipt-template.xlsx`).

---

## 9. Priorización sugerida

**Bloqueante para producción endurecida (hacer primero):**
1. **S-01** — autorización real en el gateway.
2. **S-02** — matchers faltantes de mawb (HAWB/tracking/label-templates GET).
3. **S-03** — eliminar `testFilterChain permitAll` o aislarlo por completo.
4. **N-05** — TLS real en producción.
5. **D-03 + D-01** — escaneo de dependencias y actualización de pdfbox.

**Alta (sprint siguiente):**
6. **S-04, S-05, S-06** — uniformidad de seguridad y revocación.
7. **C-01** — filtro `status` de MAWBs (bug funcional).
8. **A-01** — test de contrato ruta↔matcher (previene S-02).

**Media (deuda planificada):**
9. **C-02…C-07, T-01…T-03, F-01, F-02, N-01…N-04.**
10. **R-01, R-02** — higiene del repo (rápido, hacer en paralelo).

---

## Anexo A — Matriz de las 10 `SecurityConfig`

| Servicio | Líneas | `@Profile("!test")` | CORS | csrf | `@EnableMethodSecurity` |
|----------|--------|---------------------|------|------|--------------------------|
| gateway | 39 | ausente | deshabilitado | deshabilitado | — |
| auth | 61 | clase (23) | `withDefaults()` (31) | method-ref (32) | sí (22) |
| flight | 46 | clase (17-19) | `withDefaults()` (26) | method-ref (27) | — |
| booking | 61 | clase (22-25) | propio (27) | lambda | — |
| mawb | 55 | clase (55) | `withDefaults()` (26) | method-ref (27) | — |
| warehouse | 66 | clase (19-21) | propio (30) | method-ref (31) | — |
| uld | 73 | bean (73) | propio (30) | method-ref (31) | — |
| load-planning | 69 | bean (69) | propio | lambda | — |
| notification | 68 | bean (68) | propio | lambda | — |
| audit-reports | 71 | bean (71) | propio (59-71) | lambda | — |

## Anexo B — Rutas del gateway (`RouteConfig`)

| Prefijo | Servicio destino | Nota |
|---------|------------------|------|
| `/api/auth/**`, `/api/users/**`, `/api/audit-logs/**`, `/api/sites/**`, `/api/role-permissions/**`, `/api/commodity-types/**`, `/api/backup/**` | auth | — |
| `/api/flights/**`, `/api/airlines/**`, `/api/aircraft-types/**` | flight | sin matcher de write para aircraft-types (S-08) |
| `/api/bookings/**` | booking | matcher global de GET (S-06) |
| `/api/mawbs/**`, `/api/cargo/mawbs/**`, `/api/hawbs/**`, `/api/cargo/hawbs/**`, `/api/tracking/**`, `/api/compliance/**`, `/api/label-templates/**` | mawb | HAWB/tracking/label GET sin matcher (S-02) |
| `/api/warehouse/**`, `/api/receipts/**`, `/api/receipt-calc-config/**`, `/api/receipt-form-config/**` | warehouse | rol literal (S-07) |
| `/api/ulds/**`, `/api/uld-awbs/**`, `/api/uld-type-config/**`, `/api/uld-type-catalog/**`, `/api/scan/**` | uld | `testFilterChain` (S-03) |
| `/api/load-planning/**`, `/api/cargo/flights/**` | load-planning | `JwtAuthFilter` single-arg (S-04) |
| `/api/exports/**`, `/api/bi/**`, `/api/reports/**`, `/api/catalog/**` | audit-reports | `testFilterChain` (S-03) |
| `/api/notifications/**` | notification | `testFilterChain` (S-03) |

Todas las rutas tienen circuit breaker `forward:/fallback/<svc>` + retry (2 intentos, backoff
500 ms→2 s, multiplicador 2, `idempotent=true`).

---

*Fin del informe. Los hallazgos se basan en lectura estática del código en la fecha indicada; un
cambio posterior en los archivos citados invalida las líneas.*

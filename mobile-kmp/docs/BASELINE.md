# BASELINE — línea base de verificación (F01)

**Fecha de medición:** 7 de diciembre de 2026
**Commit medido:** `dd41514` (rama `main`)
**Módulo:** `mobile-kmp` (Kotlin Multiplatform, Android tablet primero)

Este documento responde a una sola pregunta: *¿de dónde partimos?*. Todas las
cifras se obtuvieron ejecutando los comandos de abajo en esta máquina, no de
impresiones ni de estimaciones. Las fases siguientes se comparan contra esto.

---

## 1. Comandos ejecutados

Desde `mobile-kmp/`:

```shell
./gradlew :shared:allTests
./gradlew :androidApp:lintDebug
./gradlew :androidApp:assembleDebug
```

Los tres terminaron con código de salida `0`. Se ejecutaron sin `--offline`:
con el caché vacío, `lintDebug` requiere descargar `com.android.tools.lint:lint-gradle`
y falla en modo offline.

## 2. Resultado

| Métrica | Valor | Dónde se ve |
|---------|-------|-------------|
| Tests del módulo `shared` | **32** (7 suites), 0 fallos, 0 omitidos | `shared/build/test-results/**/TEST-*.xml` |
| Errores de lint | **0** | `androidApp/build/reports/lint-results-debug.txt` |
| Warnings de lint | **34** | ídem |
| APK debug | **`androidApp-debug.apk` · 46.692.645 bytes (44,5 MiB)** | `androidApp/build/outputs/apk/debug/` |
| `versionCode` / `versionName` | `1` / `0.1.0` | `androidApp/build.gradle.kts` |
| Arranque en dispositivo | **no medido** (no hay emulador ni equipo conectado) | ver §5 |

### 2.1 Tests por suite

| Suite | Tests |
|-------|------:|
| `auth.AuthSessionManagerTest` | 7 |
| `network.GatewayAuthServiceTest` | 1 |
| `offline.OutboxSyncCoordinatorTest` | 8 |
| `permissions.PermissionPolicyTest` | 4 |
| `scanning.ScanCodeParserTest` | 1 |
| `scanning.ScanningOutboxSenderTest` | 4 |
| `wire.WireContractsTest` | 7 |

Los tests cubren sesión y MFA, política de permisos, cola offline y su
coordinador, parseo de códigos y contratos de red. La UI de Compose no tiene
pruebas: es lo esperado en la línea base y lo ataca la F02 en adelante.

### 2.2 Warnings de lint (no bloquean, se vigilan)

| Regla | Nº | Lectura |
|-------|----|---------|
| `NewerVersionAvailable` | 17 | Dependencias con versión más nueva disponible; se actualizan con criterio, no por inercia |
| `GradleDependency` | 7 | Ídem para el catálogo de versiones |
| `AndroidGradlePluginVersion` | 3 | AGP 9.3.1 va por detrás de la última estable |
| `PluralsCandidate` | 2 | Cadenas con cantidades escritas como texto simple en `strings.xml` |
| `OldTargetApi` | 1 | Revisión del target declarado frente al SDK instalado |
| `ModifierParameter` | 1 | Un `Modifier` que no sigue la convención de parámetro |
| `DataExtractionRules` | 1 | Falta declarar reglas de extracción de respaldo |
| `MissingApplicationIcon` | 1 | **Pendiente real**: aún no hay icono de lanzador; entra con el design system (F02) |
| `ConstantLocale` | 1 | `Locale` fijo en algún formateo |

Ninguno justifica bajar el umbral: el CI exige **0 errores**, y los warnings se
reducen por fase sin desactivar reglas.

## 3. CI

`.github/workflows/android-mobile.yml` ejecuta los mismos tres comandos en
`ubuntu-latest` (JDK 21 Temurin), sube el APK como artefacto si pasa y los
reportes de tests/lint si falla. Se dispara con push y PR que toquen `mobile-kmp/`
o el propio workflow, y también a mano (`workflow_dispatch`). Concurrencia por
rama con `cancel-in-progress`.

**Ejecutado en GitHub el 7 de diciembre de 2026** (commit `48b8df7`):

| Run | Resultado | Qué demuestra |
|-----|-----------|---------------|
| [47845888515](https://github.com/emmanuelsantana2885/aircargo-saas-Version1.4/actions/runs/47845888515) | ✅ success | Los 4 pasos verdes (tests, lint, APK, subida del artefacto) |
| [47847483867](https://github.com/emmanuelsantana2885/aircargo-saas-Version1.4/actions/runs/47847483867) | ❌ failure | El gate rechaza: se rompió un test a propósito en una rama desechable; el paso de tests falló, lint y APK se omitieron y el reporte se subió |

La rama de la prueba en rojo se publicó como `develop` (el push sólo dispara en
`main` y `develop`) y se eliminó del remoto al terminar, así que el repositorio
sólo conserva `main`.

## 4. Entorno medido

| Componente | Versión |
|------------|---------|
| JVM del build | Amazon Corretto 21.0.12 (LTS) |
| Gradle wrapper | 9.9.2 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.21 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 24 |
| Ktor | 3.6.1 |
| SQLDelight | 2.2.1 |
| Compose BOM | 2025.11.00 |
| Sistema | Linux (x86_64) |

## 5. Arranque medido en emulador

Primera medición real de la línea base. No sustituye a NFR-01 (≤ 2,5 s en la
tablet de referencia con Macrobenchmark, F20): es la vara de regresión de esta
máquina, repetible con `./scripts/measure-startup.sh`.

**Dispositivo:** AVD `AirCargo_Tablet_API_37.0` · `sdk_gphone64_x86_64` · API 37 ·
1920 × 1200 @ 240 dpi · renderizado software (`swiftshader_indirect`, sin ventana).
**Método:** `am start -W`; `TotalTime` es el tiempo hasta el primer fotograma.
Frío = proceso muerto antes de cada corrida (`force-stop` + `am kill`); caliente =
proceso vivo y actividad en segundo plano. Se descarta cualquier muestra cuyo
`LaunchState` no sea `COLD`.

| Métrica | Valor |
|---------|-------|
| Arranque frío (mediana de 5) | **1.177 ms** |
| Arranque frío (min–max) | 1.171–1.240 ms |
| Arranque caliente (mediana de 3) | **40 ms** |
| PSS tras arrancar | 115.298 KB (≈ 113 MiB) |
| Crashes / ANR durante la medición | **0** |

Muestras frías (ms): 1.171 · 1.177 · 1.177 · 1.181 · 1.240.
El primer arranque tras instalar el APK, con el perfil aún sin asentar, dio
1.861 ms; por eso la muestra se toma con la app ya instalada.

Lo que la medición demuestra, y lo que no:

- **Sí:** el APK instala, arranca, dibuja la pantalla de acceso y no lanza
  excepción ni ANR; el arranque es medible y estable (±5 % entre corridas), así
  que sirve para detectar regresiones en las fases siguientes.
- **No:** el emulador con renderizado software no representa el coste de GPU de
  una tablet real, y el APK es de debug (sin R8 ni baseline profile). El número
  no certifica NFR-01; eso llega en F20.

## 6. Limitaciones registradas

1. **Arranque medido solo en emulador.** Hay cifra y es repetible (§5), pero no
   hay dispositivo físico ni emulador de referencia homologado: el coste de GPU
   y el perfil de CPU de una tablet real no están representados. F20 mide con
   Macrobenchmark en el equipo de referencia.
2. **Targets iOS omitidos.** `allTests` marca `iosArm64` e `iosSimulatorArm64`
   como SKIPPED en Linux. Compilar u operar iOS exige macOS con Xcode.
3. **Prueba del gate en rojo hecha sin PR.** Se verificó con una rama desechable
   publicada como `develop` (el push solo dispara en `main` y `develop`) y se
   eliminó después; no se abrió un PR real porque `gh` no está autenticado en
   esta máquina. El efecto comprobado es el mismo: un test roto deja el pipeline
   en rojo y omite lint y APK.
4. **APK sin firmar más allá de debug.** La política de firma y los códigos de
   versión están documentados en el README; el keystore de release no existe aún
   y no debe versionarse.

## 7. Qué debe seguir igual

- `:shared:allTests` en verde y por encima de 32 tests: cada fase que añada
  lógica de dominio añade pruebas, no reemplaza.
- `:androidApp:lintDebug` con 0 errores.
- APK de debug generable en Linux sin pasos manuales.
- El `.gitignore` del módulo no debe dejar entrar `build/`, `local.properties`,
  keystores ni artefactos instalables.

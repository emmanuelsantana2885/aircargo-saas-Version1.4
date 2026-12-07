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

## 5. Limitaciones registradas

1. **Sin medición de arranque.** No hay emulador ni dispositivo conectado, así
   que no se miden tiempo de arranque en frío, memoria ni fotogramas perdidos.
   El plan lo dejaba como riesgo conocido; el CI baja el riesgo de regresión
   funcional, no de rendimiento. La primera medición real se hará cuando exista
   un AVD estable y se anotará aquí como segunda columna.
2. **Targets iOS omitidos.** `allTests` marca `iosArm64` e `iosSimulatorArm64`
   como SKIPPED en Linux. Compilar u operar iOS exige macOS con Xcode.
3. **PR de prueba no ejecutado.** El DoD pedía un PR que rompiera un test para
   ver el pipeline en rojo. No se creó porque el repo local no tiene remoto
   configurado desde esta máquina; queda como verificación pendiente del primer
   PR real. El workflow sí falla cuando una tarea falla: no hay `continue-on-error`
   ni pasos tolerantes.
4. **APK sin firmar más allá de debug.** La política de firma y los códigos de
   versión están documentados en el README; el keystore de release no existe aún
   y no debe versionarse.

## 6. Qué debe seguir igual

- `:shared:allTests` en verde y por encima de 32 tests: cada fase que añada
  lógica de dominio añade pruebas, no reemplaza.
- `:androidApp:lintDebug` con 0 errores.
- APK de debug generable en Linux sin pasos manuales.
- El `.gitignore` del módulo no debe dejar entrar `build/`, `local.properties`,
  keystores ni artefactos instalables.

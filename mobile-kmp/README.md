# AirCargo Kotlin Multiplatform

This Android-tablet-first KMP project keeps shared policy/domain code in `shared/` and the Android Jetpack Compose application in `androidApp/`. The `shared` module declares Android, iOS device, and iOS simulator targets; iOS UI and App Store packaging are not part of this phase. The earlier Flutter work under `../mobile/` is separate and is not used by this project.

Requirements: JDK 21, Android SDK Platform 36, and Android Build Tools/NDK accepted by the Android SDK manager.

Debug builds default to the Android emulator gateway at `http://10.0.2.2:8080`; only the debug manifest allows cleartext networking. Configure a deployed gateway with `-Paircargo.apiBaseUrl=https://your-gateway.example`. Release builds use HTTPS only and fall back to an intentionally invalid placeholder until a gateway URL is supplied.

Offline actions are scoped to the signed-in user and selected site. The client retries an action with its original idempotency key for up to six days; server records are retained for seven days. Older unresolved actions move to reconciliation and are not replayed automatically. Payloads are encrypted with an authenticated device key and wiped from the outbox after server confirmation; status, idempotency metadata, and local-to-server ULD mappings remain for dependency tracking.

From this directory:

```shell
./gradlew :shared:allTests        # host tests for the shared module
./gradlew :androidApp:lintDebug   # Android lint, must stay at 0 errors
./gradlew :androidApp:assembleDebug
```

Android builds can be verified on Linux. Building or running the iOS framework requires macOS and Xcode.

## Verification and CI

These three commands are the gate for every change; the last recorded run and its numbers are in [docs/BASELINE.md](docs/BASELINE.md).

`.github/workflows/android-mobile.yml` runs the same three tasks on every push and pull request that touches `mobile-kmp/`, uploads the debug APK on success and the test/lint reports on failure. A red pipeline is a blocker: do not merge on top of it.

Test results land in `shared/build/test-results/` (`TEST-*.xml`, one suite per file) and lint in `androidApp/build/reports/lint-results-debug.txt`. CI keeps uploads for 7 days because build artifacts expire faster than anyone expects.

## Version and release policy

`versionCode` / `versionName` live in `androidApp/build.gradle.kts` and follow semantic versioning bound to the delivery phases:

| Change | versionName | versionCode |
|--------|-------------|-------------|
| Phase closed (new demonstrable increment) | minor + 1 (`0.1.0` → `0.2.0`) | +1 |
| Fix on a closed phase | patch + 1 (`0.2.0` → `0.2.1`) | +1 |
| Play Store upload | never reuse | strictly greater than the last uploaded |

Every `versionCode` must be greater than the previous one, including the ones consumed by internal track uploads: Play rejects a reused code and there is no way to roll it back. Release builds require a keystore that is never committed (`*.jks` and `keystore.properties` are ignored).

## Verified environment

| Component | Version |
|-----------|---------|
| JDK | 21 (Temurin locally, Amazon Corretto 21.0.12 in the recorded baseline) |
| Gradle wrapper | 9.9.2 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.21 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 24 |
| Ktor | 3.6.1 |
| SQLDelight | 2.2.1 |

`local.properties` is per machine and never committed; the SDK location is resolved by the Gradle Android plugin from the environment or from that file.
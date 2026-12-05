# AirCargo Kotlin Multiplatform

This Android-tablet-first KMP project keeps shared policy/domain code in `shared/` and the Android Jetpack Compose application in `androidApp/`. The `shared` module declares Android, iOS device, and iOS simulator targets; iOS UI and App Store packaging are not part of this phase. The earlier Flutter work under `../mobile/` is separate and is not used by this project.

Requirements: JDK 21, Android SDK Platform 36, and Android Build Tools/NDK accepted by the Android SDK manager.

Debug builds default to the Android emulator gateway at `http://10.0.2.2:8080`; only the debug manifest allows cleartext networking. Configure a deployed gateway with `-Paircargo.apiBaseUrl=https://your-gateway.example`. Release builds use HTTPS only and fall back to an intentionally invalid placeholder until a gateway URL is supplied.

Offline actions are scoped to the signed-in user and selected site. The client retries an action with its original idempotency key for up to six days; server records are retained for seven days. Older unresolved actions move to reconciliation and are not replayed automatically. Payloads are encrypted with an authenticated device key and wiped from the outbox after server confirmation; status, idempotency metadata, and local-to-server ULD mappings remain for dependency tracking.

From this directory:

```shell
./gradlew :shared:allTests
./gradlew :androidApp:assembleDebug
```

Android builds can be verified on Linux. Building or running the iOS framework requires macOS and Xcode.
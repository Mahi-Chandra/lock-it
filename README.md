# Lock It

A local-only Android app lock built with Kotlin, Jetpack Compose, and Material You (Material Design 3).

> Status: early foundation (`step-00`). Currently displays a placeholder screen.

## Features (planned)

- Local-only operation: no accounts, no cloud, no analytics, no `INTERNET` permission.
- Unlock methods: PIN, pattern, alphanumeric password, or biometric.
- Per-app lock overrides and timeouts (Immediately, 2 minutes, 5 minutes).
- Light, Dark, and AMOLED themes with dynamic color on Android 12+.
- Slide-in navigation drawer.

## Download & Install (testing builds)

1. Open the **Releases** tab on GitHub and download `lock-it-step-XX-debug.apk`.
2. Open the downloaded file on your Android device (Android 8.0 / API 26+).
3. Allow installing from unknown sources if prompted.

All test APKs are signed with the shared debug keystore (`app/test-debug.keystore`, debug use only, **not a secret**) so newer step APKs install directly over older ones without wiping app data.

## Permissions (planned)

- **Usage access**: detect which app is currently in the foreground.
- **Display over other apps**: reliably show the lock screen on top of locked apps.
- **Notifications** (Android 13+): persistent foreground-service notification and pause timer.
- **Biometric**: optional fingerprint/face unlock shortcut.
- **Boot completed**: restart protection after device reboot.

No `INTERNET` or `QUERY_ALL_PACKAGES` permissions are requested.

## Local Build

Requirements: JDK 21 (or 17) and Android SDK with API 35 installed.

```bash
./gradlew spotlessCheck detekt lintDebug testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project Structure

- `app/` — Application entry point, MainActivity, navigation, Hilt wiring
- `core/` — `model`, `common`, `designsystem`, `data`, `security`
- `feature/` — `onboarding`, `home`, `apps`, `customlock`, `settings`, `lockscreen`
- `engine/` — Foreground service, foreground detection, lock decision logic
- `design/` — Original UI design references (not a Gradle module)
- `docs/` — Per-step manual test checklists and asset docs

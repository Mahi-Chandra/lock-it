# Changelog

All notable changes to Lock It will be documented in this file.

## [step-12] - 2026-12-30

### Added
- `ProtectionNotificationFormatter` (unit-tested) with live timed pause countdown (`"Paused · MM:SS left"`), indefinite pause, protected count, and revoked-permissions copy.
- Screen-aware countdown ticker in `ProtectionService` so the notification stays synced with Home while paused and stops when the screen turns off.
- Runtime revocation handling in `ProtectionService` for both Usage access and Display over other apps.
- Live health check in `LockItNavShell` flipping **Home** to **Unprotected + Fix now** when permissions are missing or the protection service is stopped, recovering automatically once fixed.
- Reusable **Keep Lock It running** screen (`KeepRunningScreen`) linked from **Fix now** and **Settings**, with live permission status, **Restart protection**, and OEM battery tips.
- Unit test coverage in `HomeViewModelTest` and `docs/test-step-12.md`.

## [step-11] - 2026-12-30

### Added
- Full `LockScreen` and `LockScreenViewModel` in `:feature:lockscreen` supporting **PIN**, **Pattern**, and **Password** inputs with per-app custom credential resolution, biometric button/auto-prompt, wrong-attempt shake animation, haptic feedback, and `"Protected by Lock It"` footer.
- Real `LockActivity` (`FragmentActivity`) with translucent `Theme.LockIt.LockScreen`, Android 12+ window blur-behind with scrim fallback, `FLAG_SECURE`, `showWhenLocked`, `excludeFromRecents`, and Back-to-Home dismissal.
- Unit tests in `LockScreenViewModelTest` and `docs/test-step-11.md`.

### Removed
- Temporary `TempLockActivity` from Step 10.

## [step-10] - 2026-12-30

### Added
- Pure-Kotlin `LockDecisionEngine` in `:engine` with unit tests covering timeouts, per-app overrides, pause/resume, rapid switching, screen off, own-package/launcher handling, rotation, and reboot reset (`LockDecisionEngineTest`).
- `ForegroundAppMonitor` (`UsageStatsManager.queryEvents`), `LockSessionTracker`, `ProtectionService` (foreground `specialUse`, stops polling while screen is off, low-importance notification), `ProtectionController`, `PauseAlarmScheduler` + `PauseResumeReceiver`, and `BootReceiver`.
- Temporary full-screen `TempLockActivity` (`"Locked: <package>"` + **Unlock** button) bound via `LockLauncher` for Step 10 end-to-end device verification.
- Manifest permissions: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `RECEIVE_BOOT_COMPLETED` (still no `INTERNET` or `QUERY_ALL_PACKAGES`).
- Auto-start hook in `MainActivity.onResume` and `docs/test-step-10.md`.

## [step-09] - 2026-12-30

### Added
- Reusable `CredentialInputPane` and `LockType` icon/label helpers in `:core:designsystem`.
- **Custom Lock** list & per-app detail screens in `:feature:customlock` with search, custom rule subtitles (`"Default"` / `"Pattern · Immediately"`), lock type & timeout selectors, set + confirm custom credential flow, and **Reset to default**.
- **Settings** screen in `:feature:settings` with instant **Light / Dark / AMOLED** theme cards, **Biometric unlock** toggle (with enrollment check), **Change default lock** flow (verify current → choose → set/confirm), **Default lock timeout** chips, and battery optimization guidance card.
- Replaced the remaining placeholder destinations in `LockItNavShell`.
- Added unit tests in `CustomLockViewModelTest` and `SettingsViewModelTest`, plus `docs/test-step-09.md`.

## [step-08] - 2026-12-30

### Added
- `AppIconCache` (`LruCache` with off-main-thread loading) in `:core:data` for smooth scrolling with 100+ apps.
- Reusable `LockItSearchBar` pill component in `:core:designsystem` with clear button and previews.
- **Apps** screen in `:feature:apps` (`AppsScreen`, `AppsViewModel`) with live search, **All / Locked / Unlocked** filter chips, persistent Room lock toggles, peeking mascot empty search state (**Clear search**), and empty filter states — no sort control.
- Wired `AppsScreen` into `LockItNavShell` with unit tests in `AppsViewModelTest` and `docs/test-step-08.md`.

## [step-07] - 2026-12-30

### Added
- `ProtectionState` enum (`PROTECTED`, `PAUSED`, `UNPROTECTED`) in `:core:model`.
- Duration and locked-app count formatters in `:core:common` (`DurationFormatterTest`).
- Reusable animated `Mascot` component in `:core:designsystem` with storyboard-driven idle loop (blink, wave, yawn, peek, subtle float), tap-to-wave reaction, lifecycle pause/resume, and reduce-motion support.
- `HomeScreen` and `HomeViewModel` in `:feature:home` covering Protected, Paused (timed countdown & indefinite), and Unprotected states, pause duration bottom sheet (5m / 15m / 1h / indefinite), auto-resume on expired pause, and top bar shortcuts.
- Wired `HomeScreen` into `LockItNavShell` with unit tests in `HomeViewModelTest` and `docs/test-step-07.md`.

## [step-06] - 2026-12-30

### Added
- Reusable credential input components in `:core:designsystem`: `PinDotsIndicator`, `PinNumericKeypad`, `PatternLockGrid`, and `PasswordLockInput` (with Compose previews).
- 5-screen onboarding flow in `:feature:onboarding`: Welcome (waving mascot), Choose lock type, Set & confirm lock (PIN, Pattern, Password), Enable biometric (auto-skipped when unavailable), and Grant permissions + Done (celebrating mascot).
- `PermissionStatusChecker` & `PermissionIntents` reading real system state for Usage access, Display over other apps, and Notifications, refreshing automatically on resume.
- Onboarding resume persistence (`onboardingStep`, `pendingLockType`) in `SettingsRepository`.
- Onboarding gate in `MainActivity` with zero-flicker loading before DataStore emits.
- Debug-only **Reset onboarding (debug)** button in `DesignPreviewScreen`.
- Manifest permissions: `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS` (still no `INTERNET` or `QUERY_ALL_PACKAGES`).
- Unit tests in `OnboardingViewModelTest` and `docs/test-step-06.md`.

## [step-05] - 2026-12-29

### Added
- `:core:security` credential layer:
  - `CredentialHasher` (PBKDF2-HMAC-SHA256, 210,000 iterations, random 16-byte salt, constant-time comparison).
  - `PatternSerializer` (canonical validation and serialization for 3×3 pattern grids).
  - `AndroidKeystoreSecretCipher` (AES-256-GCM key in Android Keystore).
  - `FileCredentialStore` (encrypted blobs in `noBackupFilesDir` with SHA-256 filenames).
  - `CredentialManager` (set, verify, delete, tampering/key-loss handling via `VerifyResult.NEEDS_RESET`).
  - `BiometricHelper` (`BIOMETRIC_STRONG` availability check and `BiometricPrompt` wrapper).
  - Hilt bindings in `SecurityModule`.
- `<uses-permission android:name="android.permission.USE_BIOMETRIC" />` in `AndroidManifest.xml`.
- Security unit tests (`CredentialHasherTest`, `PatternSerializerTest`, `CredentialManagerTest`) and `docs/test-step-05.md`.

## [step-04] - 2026-12-29

### Added
- Domain models in `:core:model`: `AppRule`, `LockItSettings` (with `defaultTimeout = Timeout.TWO_MIN` and `PAUSED_INDEFINITELY`), and `InstalledApp`.
- DataStore Preferences `SettingsRepository` and `DataStoreSettingsRepository` in `:core:data` with safe enum fallback parsing.
- Room database (`LockItDatabase`), `AppRuleEntity`, `AppRuleDao`, `LockItTypeConverters`, `RoomAppRuleRepository`, and effective lock/timeout resolution helpers.
- `InstalledAppsSource` querying launchable apps via manifest `<queries>` (no `QUERY_ALL_PACKAGES`), excluding Lock It itself, and observing package install/remove/replace broadcasts.
- Hilt DI wiring (`DataProvidesModule`, `DataBindsModule`).
- Live `themeMode` collection in `MainActivity` so theme switches apply instantly and persist.
- Debug-only `InstalledAppsDebugScreen` accessible from the Design preview screen (excluded from release builds).
- Unit tests for `DataStoreSettingsRepository`, `RoomAppRuleRepository`, and `LockItTypeConverters`, plus `docs/test-step-04.md`.

## [step-03] - 2026-12-29

### Added
- `LockItTopBar` reusable top app bar component in `:core:designsystem` with Compose preview.
- `ModalNavigationDrawer` navigation shell (`LockItNavShell`) with header (Lock It icon, title, close button) and pill-highlighted items: **Home**, **Apps**, **Custom Lock**, **Settings**.
- `navigation-compose` `NavHost` with placeholder screens and smooth fade transitions.
- Predictive back support (`enableOnBackInvokedCallback="true"` and drawer `BackHandler`) and edge-to-edge safe drawing insets.
- Debug-only Design preview trigger moved to tapping **"Lock It"** in the drawer header 5 times (excluded from release builds).
- Unit tests in `LockItDestinationTest` and Step 03 manual test checklist (`docs/test-step-03.md`).

## [step-02] - 2026-12-29

### Added
- Core models in `:core:model`: `ThemeMode`, `LockType`, `Timeout` with unit tests.
- `LockItTheme` supporting Light, Dark, and pure-black AMOLED modes, dynamic color on API 31+ with fallback static tokens below.
- Design system typography (`Nunito`, `Commissioner`, `Source Code Pro`), shapes, spacing tokens, and motion specs.
- Reusable Material 3 components with Compose previews: buttons (`LockItPrimaryButton`, `LockItTonalButton`, `LockItIconButton`), chips (`LockItFilterChip`, `LockItTimeoutChipGroup`), rows (`LockItAppSwitchRow`, `LockItSettingRow`), cards (`LockItThemeChoiceCard`, `LockItLockTypeCard`), `LockItBottomSheet`, `LockItDrawerItem`, `LockItTimerChip`, and `LockItStatusHeadline`.
- Hidden debug-only Design Preview screen (tap "Lock It" 5 times in debug builds; excluded from release builds).
- Unit tests in `LockItColorSchemesTest` and Step 02 manual test checklist (`docs/test-step-02.md`).

## [step-01] - 2026-12-20

### Added
- Reproducible extraction script `tools/extract_assets.py` and asset catalog `docs/assets.md`.
- 7 lossless transparent WebP mascot poses in `core/designsystem/src/main/res/drawable-nodpi/`.
- Adaptive launcher icon (lavender background `#E9E6FA`, mascot foreground, Android 13+ monochrome silhouette layer) wired into `app/src/main/AndroidManifest.xml`.
- Bundled static TTF fonts: Nunito (600/700/800), Commissioner (400/500), and Source Code Pro (500/600).
- Generated `LockItColorTokens` (Light, Dark, AMOLED) from the design system YAML plus unit tests in `ColorTokensTest`.
- Step 01 manual test checklist (`docs/test-step-01.md`).

## [step-00] - 2026-12-20

### Added
- Initial repository setup (`.gitignore`, `README.md`, `CHANGELOG.md`).
- Original UI design archives extracted untouched into `design/lock_it_1/` and `design/lock_it_2/`.
- Multi-module Gradle project (Kotlin DSL, version catalog `gradle/libs.versions.toml`, Compose BOM, Hilt + KSP).
- Placeholder `app` module showing the "Lock It" screen with edge-to-edge enabled and `allowBackup="false"`.
- Shared debug signing keystore (`app/test-debug.keystore`) wired to the `debug` build type.
- Spotless (ktlint) and Detekt static analysis configuration.
- GitHub Actions workflow (`.github/workflows/build.yml`) running checks, unit tests, lint, `assembleDebug`, artifact uploads, and pre-release APK publishing on `step-*` tags.
- Step 00 manual test checklist (`docs/test-step-00.md`).

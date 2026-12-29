# Step 04 — Manual Test Checklist

## What changed
- Added `AppRule`, `LockItSettings`, and `InstalledApp` models in `:core:model` (default timeout: **2 minutes**).
- Implemented DataStore Preferences `SettingsRepository` for theme, biometric, default lock type, default timeout, onboarding done, protection enabled, `pausedUntil`, and `protectionStartedAt`.
- Implemented Room database (`LockItDatabase`) with `AppRuleEntity`, `AppRuleDao`, type converters, and `AppRuleRepository`.
- Implemented `InstalledAppsSource` using `<queries>` (no `QUERY_ALL_PACKAGES`), excluding Lock It itself, sorting alphabetically, and refreshing on package changes.
- Wired `themeMode` directly into `MainActivity` so theme changes apply **instantly** and persist across restarts.
- Added a debug-only **Installed apps** screen reachable from the Design preview screen.

## How to test
1. Download `lock-it-step-04-debug.apk` from the `step-04` GitHub Release and install it over `step-03`.
2. Open the drawer and tap **"Lock It"** **5 times** to open **Design preview**.
3. Tap **Dark** or **AMOLED** theme card, close the preview, then close and reopen the app — confirm the chosen theme persists across restarts.
4. Reopen **Design preview** and tap **View installed apps (debug)**.
5. Confirm launchable apps appear with their icons, names, and package names, and **Lock It itself is excluded**.
6. Scroll through the list quickly to confirm smooth scrolling.

## Expected result
- Updates in place cleanly over `step-03`.
- Theme persists immediately across app restarts.
- Installed apps list loads real launchable apps using `<queries>` (no `QUERY_ALL_PACKAGES` permission).
- Lock It does not appear in its own installed apps list.

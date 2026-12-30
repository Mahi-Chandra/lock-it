# Step 09 — Manual Test Checklist

## What changed
- Added reusable `CredentialInputPane` and `LockType` display/icon helpers in `:core:designsystem`.
- Built **Custom Lock** in `:feature:customlock` matching `custom_lock` and `custom_lock_app_detail`:
  - Searchable list showing each app's icon, name, and active rule subtitle (`"Default"` or e.g. `"Pattern · Immediately"`).
  - Empty search state with the peeking mascot and **Clear search**.
  - Per-app detail screen with **Lock type** (`Use default`, `PIN`, `Pattern`, `Password`), **Re-lock timeout** (`Use default`, `Immediately`, `2 minutes`, `5 minutes`), **Save**, and **Reset to default**.
  - Picking a custom lock type leads into a set + confirm credential flow stored encrypted under `app:<package>`.
- Built **Settings** in `:feature:settings` matching `settings`:
  - **Theme** choice cards (**Light**, **Dark**, **AMOLED**) with instant live switching.
  - **Biometric unlock** switch (checks real strong biometric enrollment and refreshes on resume).
  - **Change default lock** flow (verify current lock → choose type → set + confirm new lock).
  - **Default lock timeout** chips (`Immediately`, `2 minutes`, `5 minutes`).
  - **Keep Lock It running** battery optimization note with a shortcut to app settings.
- Replaced the final navigation placeholders in `LockItNavShell`.
- Added unit tests in `CustomLockViewModelTest` and `SettingsViewModelTest`.

## How to test
1. Download `lock-it-step-09-debug.apk` from the `step-09` GitHub Release and install it over `step-08`.
2. Open **Custom Lock** from the drawer:
   - Search for an app, open it, choose a custom lock type (e.g., **Pattern**) and **Immediately**, tap **Save**, draw + confirm the pattern.
   - Verify the list row now reads **`Pattern · Immediately`** in primary color.
   - Open the app again, tap **Reset to default**, and verify it returns to **`Default`**.
   - Force-close and reopen — verify custom rules persist.
3. Open **Settings** from Home or the drawer:
   - Switch between **Light**, **Dark**, and **AMOLED** — confirm the entire app updates immediately and persists on restart.
   - Toggle **Biometric unlock** and change **Default lock timeout**.
   - Tap **Change default lock**, enter your current lock (try a wrong one first), pick a new type/lock, confirm it, and verify the subtitle updates.
   - Confirm the **Keep Lock It running** card opens Lock It's Android app settings page.

## Expected result
- All 4 main destinations (**Home**, **Apps**, **Custom Lock**, **Settings**) are now live with no placeholder screens remaining.
- Theme, timeout, biometric preference, default credential, and per-app custom rules all persist across restarts.

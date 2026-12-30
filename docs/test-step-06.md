# Step 06 — Manual Test Checklist

## What changed
- Added reusable credential input components in `:core:designsystem`: `PinDotsIndicator` / `PinNumericKeypad`, `PatternLockGrid`, and `PasswordLockInput`.
- Added the 5-screen **Onboarding flow** in `:feature:onboarding`:
  1. Welcome (waving mascot, `"Your apps, safe and sound"`, **Get started**).
  2. Choose lock type (**PIN**, **Pattern**, **Alphanumeric password**).
  3. Set + confirm credential for all 3 lock types (stored encrypted via `CredentialManager`).
  4. Enable biometric (**Enable** / **Skip for now**; automatically skipped if no strong biometric is enrolled).
  5. Permissions + done (live system state for **Usage access**, **Display over other apps**, and **Notifications** with deep links that refresh on return, celebrating mascot card, **Done**).
- Onboarding progress persists so killing the app mid-onboarding resumes where you left off.
- Added `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, and `POST_NOTIFICATIONS` permissions to `AndroidManifest.xml` (still no `INTERNET` and no `QUERY_ALL_PACKAGES`).
- Added a debug-only **Reset onboarding (debug)** button inside the Design preview screen.

## How to test
1. Download `lock-it-step-06-debug.apk` from the `step-06` GitHub Release and install it over `step-05` (or uninstall/reinstall for a completely fresh install).
2. Complete the 5-screen onboarding flow:
   - On **Set lock**, try a mismatched confirmation first to verify the error message, then enter the matching credential.
   - *(Optional)* Force-close the app halfway through onboarding and reopen — confirm it resumes on the same step.
   - On **Grant permissions**, tap each permission row to open system settings, grant one, return, and verify the pill flips from **Disabled** to **Enabled**.
   - Tap **Done** to reach Home.
3. Close and reopen the app — confirm it opens straight to Home (not onboarding).
4. *(Optional)* Open the drawer → tap **"Lock It"** 5 times → **Reset onboarding (debug)** to test Pattern and Password setup too.

## Expected result
- Fresh installs open directly into onboarding with zero flash.
- Devices without enrolled biometrics automatically skip step 3 (Enable biometric).
- All 3 permission rows reflect real system state and update immediately when returning from Settings.
- Completing onboarding lands on Home and persists across restarts.

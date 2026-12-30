# Step 12 — Manual Test Checklist

## What changed
- Added pure-Kotlin `ProtectionNotificationFormatter` in `:engine` with unit tests (`ProtectionNotificationFormatterTest`):
  - Protected: `"Lock It is protecting N apps"` (singular/plural).
  - Timed pause: `"Paused · MM:SS left"` (stays live-synced with Home's countdown while screen is on, stops when screen is off).
  - Indefinite pause: `"Protection is paused until you turn it on"`.
  - Revoked permissions: `"Permissions needed — tap to fix"`.
- Updated `ProtectionService` to detect revoked **Usage access** or **Display over other apps** while running, halt polling safely, and update the notification immediately.
- Added live health checks on resume in `LockItNavShell`: if Usage access, Display over other apps, or the protection service is stopped, **Home** flips to **Unprotected** (peeking mascot) with the specific reason and a **Fix now** button.
- Added the reusable **Keep Lock It running** screen (`KeepRunningScreen`), linked from both **Fix now** on Home and the battery card in **Settings**:
  - Live permission status rows (**Usage access**, **Display over other apps**, **Notifications**) with one-tap deep links and auto-refresh on resume.
  - **Restart protection** button if permissions are granted but the service was stopped.
  - Short OEM battery guidance (Samsung, Xiaomi/Poco, Oppo/Realme/OnePlus, Vivo) + **Open app settings**.

## How to test
1. Download `lock-it-step-12-debug.apk` from the `step-12` GitHub Release and install it over `step-11`.
2. Pause protection for **5 minutes** — pull down the notification shade and confirm the notification counts down (`"Paused · 04:59 left"`) in sync with Home's timer chip.
3. Resume protection — confirm the notification returns to `"Lock It is protecting N apps"`.
4. Go to Android Settings → revoke **Usage access** or **Display over other apps** → return to **Lock It**.
   - Confirm Home flips to the **peeking** mascot (**Unprotected**) with the exact missing permission message and **Fix now**.
   - Tap **Fix now**, re-grant the permission, return — confirm Home automatically recovers to **Protected**.
5. Open **Settings** → tap **Keep Lock It running** to check the live permission list and OEM battery tips.
6. *(Optional)* Reboot the device and confirm protection restarts automatically after unlock.

## Expected result
- Notification countdown stays synced with Home while paused and pauses updating when the screen is off.
- Revoking permissions or stopping the service immediately surfaces **Unprotected + Fix now** and recovers automatically when fixed.

# Step 11 — Manual Test Checklist (Real Lock Screen Checkpoint 🛑)

## What changed
- Built `LockScreenViewModel` and `LockScreen` in `:feature:lockscreen` matching `lock_screen_pin_wrong_attempt`, `lock_screen_pattern`, and `lock_screen_password` in Light, Dark, and AMOLED:
  - Target app icon + name header.
  - **PIN** keypad with optional fingerprint button and `"Protected by Lock It"` footer.
  - **Pattern** 3×3 grid with optional `"Use fingerprint"` button.
  - **Password** field with show/hide toggle, **Unlock** button, and optional `"Use fingerprint"` button.
  - Wrong-attempt error color, message (`"Wrong PIN, try again"` / `"Wrong pattern"` / `"Wrong password"`), shake animation, and haptic tick (no lockout).
  - Resolves per-app custom lock type & credential, falling back to default if a custom credential is missing.
- Replaced `TempLockActivity` with the real `LockActivity` (`FragmentActivity`) using:
  - Translucent theme (`Theme.LockIt.LockScreen`) with Android 12+ window blur-behind (`FLAG_BLUR_BEHIND` + `blurBehindRadius`) and graceful scrim fallback when blur is off or unavailable.
  - `FLAG_SECURE` (blocks screenshots and recents previews), `showWhenLocked`, `excludeFromRecents`, and its own task affinity.
  - Automatic `BiometricPrompt` on open when enabled and enrolled.
  - Back press sends the user to Home (never revealing the locked app).
- Added unit tests in `LockScreenViewModelTest`.

## How to test (Real Phone Checkpoint)
1. Download `lock-it-step-11-debug.apk` from the `step-11` GitHub Release and install it over `step-10`.
2. Lock 3 apps in **Apps**:
   - Leave App A on **Default** lock & timeout (2 min).
   - Set App B in **Custom Lock** to **Pattern** + **Immediately**.
   - Set App C in **Custom Lock** to **Password** + **5 minutes**.
3. Open each app and verify:
   - The real lock screen appears immediately with blurred background (or clean dark scrim if cross-window blur is disabled on your device).
   - Enter a wrong PIN / pattern / password → confirm error color, message, shake animation, and haptic vibration.
   - Unlock with the correct credential → app opens cleanly underneath.
   - Try fingerprint/biometric auto-prompt and the manual fingerprint button (if enabled).
4. Press **Back** on the lock screen → confirm it takes you to your phone's Home screen.
5. Take a screenshot while the lock screen is visible (or check Recents) → confirm `FLAG_SECURE` blocks capture.
6. Switch themes in **Settings** (Light / Dark / AMOLED) and lock an app again to check all 3 themes.

## Expected result
- PIN, Pattern, Password, and Biometric all unlock accurately with per-app custom rules and timeouts.
- Wrong attempts shake + vibrate with clear error feedback and no lockout.
- Back never reveals the locked app; screenshots/recents are blocked by `FLAG_SECURE`.

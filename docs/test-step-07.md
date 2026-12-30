# Step 07 — Manual Test Checklist

## What changed
- Added `ProtectionState` (`PROTECTED`, `PAUSED`, `UNPROTECTED`) in `:core:model`.
- Added duration and count formatting helpers in `:core:common` (`formatElapsedDuration`, `formatRemainingCountdown`, `formatLockedAppsCount`) with unit tests.
- Built the reusable animated `Mascot` composable in `:core:designsystem`:
  - Data-driven idle storyboard (resting → blink → wave → yawn → peek → resting) with subtle float motion.
  - Tap reaction that briefly waves before resuming the idle loop.
  - Lifecycle-aware (pauses off-screen) and respects system reduce motion (`ANIMATOR_DURATION_SCALE == 0`).
- Built the full **Home** screen in `:feature:home` (`HomeScreen` & `HomeViewModel`):
  - **Protected**: happy mascot, `"Your apps are protected"`, live locked apps count, elapsed timer chip.
  - **Paused**: sleepy mascot, `"Protection is paused"`, remaining countdown chip (or `"Paused"` for indefinite), **Resume protection** button.
  - **Unprotected**: peeking mascot, `"Your apps are not protected"`, **Resume protection** (or **Fix now** when wired in Step 12).
  - Top bar with drawer button, Apps shortcut, Settings shortcut, and lock protection switch.
  - Bottom sheet with 2×2 pause durations: **5 minutes**, **15 minutes**, **1 hour**, **Until I turn it on**.
  - Timed pauses auto-resume when the countdown hits zero.
- Wired `HomeScreen` into `LockItNavShell`.
- Added unit tests in `DurationFormatterTest` and `HomeViewModelTest`.

## How to test
1. Download `lock-it-step-07-debug.apk` from the `step-07` GitHub Release and install it over `step-06`.
2. Open the app — confirm Home shows the happy mascot, `"Your apps are protected"`, `"0 apps locked"`, and the elapsed timer chip.
3. Watch the mascot for ~10–15 seconds to see it subtly float, blink, wave, yawn, and peek.
4. Tap the mascot — confirm it waves briefly and then returns to idling.
5. Toggle the top-right lock switch OFF — confirm the **Pause protection** bottom sheet appears with 4 options.
6. Choose **5 minutes** — confirm Home switches to the sleepy mascot, `"Protection is paused"`, a live countdown chip (`04:59`...), and **Resume protection**.
7. Tap **Resume protection** (or toggle the switch ON) — confirm Home returns to Protected and the elapsed timer counts up from `00:00:00`.
8. Test the top bar **Apps** and **Settings** icons and try Light, Dark, and AMOLED themes via the debug Design preview.
9. *(Optional)* Turn on **Remove animations** in Developer options and reopen Home — confirm the mascot stops floating and idling.

## Expected result
- Home renders cleanly in Light, Dark, and AMOLED themes with smooth transitions between states.
- Pause/resume state persists across app restarts and timed pauses resume automatically when expired.
- Mascot idles smoothly, reacts to taps, and respects reduce motion.

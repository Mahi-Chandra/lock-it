# Step 10 — Manual Test Checklist (Engine Checkpoint 🛑)

## What changed
- Added pure-Kotlin `LockDecisionEngine` in `:engine` with exhaustive unit tests (`LockDecisionEngineTest`):
  - Enforces pause state (timed & indefinite), per-app lock rules, per-app vs default timeout (`lastLeftForegroundAt`), immediate timeout (without re-locking right after unlock), rotation/duplicate events, rapid app switching, screen-off handling, protection resume inside a locked app, and reboot reset.
- Added `ForegroundAppMonitor` (polls `UsageStatsManager.queryEvents` every 300 ms while screen is on; stops completely when screen is off).
- Added `ProtectionService` (foreground `specialUse` service, low-importance silent notification, `START_STICKY`), `ProtectionController`, `PauseAlarmScheduler` + `PauseResumeReceiver` (`AlarmManager` auto-resume), and `BootReceiver` (restarts after reboot/update).
- Added temporary full-screen `TempLockActivity` (`"Locked: <package>"` + **Unlock** button; Back goes to Home) to verify the full pipeline end to end before building the real lock screen in Step 11.
- Added `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, and `RECEIVE_BOOT_COMPLETED` to `AndroidManifest.xml` (still no `INTERNET` and no `QUERY_ALL_PACKAGES`).
- `MainActivity` starts `ProtectionService` automatically on resume once onboarding is done and Usage access is granted.

## How to test (Real Phone Checkpoint)
1. Download `lock-it-step-10-debug.apk` from the `step-10` GitHub Release and install it over `step-09`.
2. Open **Lock It** — verify a quiet notification appears: `"Lock It is protecting N apps"`. *(Make sure Usage access and Display over other apps are granted!)*
3. In **Apps**, lock 2 apps (e.g., Calculator and Gallery).
4. In **Custom Lock**, set one app to **Immediately** and leave the other on **Default (2 minutes)**.
5. Go to Home and open the **Immediately** app → verify `"Locked: <package>"` appears immediately. Tap **Unlock** → verify the app stays unlocked while you use it. Press Home and reopen it → verify it locks again immediately.
6. Test the **2 minutes** app → unlock it, switch to Home for ~10 seconds, reopen → verify it stays unlocked.
7. Press Back on the temporary lock screen → verify it takes you to your phone's Home screen (never revealing the locked app).
8. Pause protection from Home for **5 minutes** → verify opening locked apps does NOT lock, and the notification reads `"Protection is paused"`. Resume and verify locking returns.
9. *(Optional)* Reboot your phone and confirm the notification comes back automatically after unlock.

## Expected result
- Locked apps reliably trigger `"Locked: <package>"`, unlocking works, Back goes Home, timeouts behave accurately, and pause/resume stops and resumes locking.

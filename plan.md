# Lock It — Build Plan (plan.md)

> Read this file fully before writing any code. `roadmap.md` is the step-by-step execution order; this file is the spec.
> The owner is **Mahi**. Every commit, tag, and release must go out **under Mahi's own GitHub identity** (see section 12).

---

## 1. What we are building

**Lock It** is a local-only Android app lock. The user picks which installed apps are locked. When a locked app is opened, Lock It shows its own lock screen on top, and the app only becomes usable after a correct PIN / pattern / password, or biometric.

Hard rules from the owner:

- **No sign-in, no accounts, no server, no analytics, no internet permission.** Everything is stored on the device.
- Unlock methods: **PIN, pattern, alphanumeric password, or biometric**. Nothing else.
- Per-app timeout: **Immediately, 2 minutes, 5 minutes**. The default timeout is **2 minutes**.
- Themes: **Light, Dark, AMOLED**, chosen in Settings.
- **Material You (Material Design 3), strictly.** Dynamic color from the wallpaper on Android 12+.
- Navigation through a **slide-in side drawer** (modal navigation drawer), not a bottom bar.
- Simple to use. If a feature is not in the designs or this plan, do not add it.

## 2. Source of truth: the Stitch designs

The designs live in two zips the owner uploaded (`lock_it_1.zip`, `lock_it_2.zip`). Copy them into the repo under `design/` **unchanged** so they can always be consulted (`design/lock_it_1/`, `design/lock_it_2/`). Each screen folder has a `code.html` (Tailwind HTML export) you read for layout, spacing, copy, and component structure. You are not shipping HTML; you are rebuilding it natively in Jetpack Compose.

`design/lock_it_1/stitch_lock_it_android_ui/lock_it_material_you_design_system.md` is the design system: colors, typography, spacing, shapes, motion, voice. Treat it as binding.

### 2.1 Screen inventory (design folder → app screen)

| Design folder | App screen / state |
|---|---|
| `onboarding_welcome` | Onboarding 1: welcome (waving mascot, "Your apps, safe and sound", Get started) |
| `onboarding_choose_lock_type` | Onboarding 2: PIN / Pattern / Alphanumeric password cards, Continue |
| `onboarding_set_your_lock` | Onboarding 3: set + confirm credential (**only the PIN version is designed**) |
| `onboarding_enable_biometric` | Onboarding 4: Enable / Skip for now |
| `onboarding_permissions_done` | Onboarding 5: permissions checklist + "All set!" + Done |
| `home_protected_light`, `home_happy_*` | Home, protected state (happy mascot, lock-duration timer chip) |
| `home_paused_dark`, `home_sleepy_*` | Home, paused state (sleepy mascot, remaining time chip, Pause sheet) |
| `home_unprotected_amoled` | Home, unprotected state ("Resume protection") |
| `home_side_panel` | Navigation drawer open |
| `home_waving_*`, `home_celebrating_*`, `home_stern_*`, `home_peeking_*`, `home_thinking_*` | Mascot pose variants of Home, in light and dark. Used as the pose references for the idle loop |
| `mascot_pose_sheet_idle_storyboard` | Pose list + idle loop timing (0s neutral, 3s blink, 6s wave, 9s yawn, 12s peek, 15s resting) |
| `apps_locked_unlocked` | Apps page: search, filter chips (All / Locked / Unlocked), list with switches |
| `apps_empty_search_state` | Apps page: empty search result |
| `custom_lock` | Custom Lock page: search + list of apps, each showing "Default" or "Pattern · Immediately" |
| `custom_lock_app_detail` | Per-app page: Lock type (Use default / PIN / Pattern / Password), Re-lock timeout (Use default / Immediately / 2 minutes / 5 minutes), Save, Reset to default |
| `settings` | Settings: Theme (Light / Dark / AMOLED), Biometric unlock switch, Change default lock, Default lock timeout |
| `lock_screen_pin_wrong_attempt` | Lock screen: PIN keypad, error "Wrong PIN, try again", fingerprint key, "Protected by Lock It" |
| `lock_screen_pattern` | Lock screen: pattern grid + fingerprint |
| `lock_screen_password` | Lock screen: password field with visibility toggle, Unlock button + fingerprint |

### 2.2 Where the designs differ from the original brief (the designs win)

1. The **default timeout** is changed in **Settings** (not at the top of Custom Lock). The Custom Lock page is just search + app list.
2. The Apps page has **no sort control**. Only search and the All / Locked / Unlocked chips. Do not build sorting.
3. The Home screen has three top buttons: **Apps**, **Settings**, and a third button that is **Pause protection** when protected, **Resume** when paused or off.
4. Home shows a **timer chip at the bottom**: a counting-up "time protected so far" duration when protected (e.g. `04:28:15`), and a remaining countdown when paused (e.g. `14:32`). **Confirmed by the owner.** The count-up starts at `protectionStartedAt`, which resets whenever protection is resumed or turned on, and is not shown in the unprotected state.
5. Tapping the mascot makes it **wave** (quick reaction).
6. The mascot has **7 state poses** (not 8): happy, sleepy, waving, celebrating, stern, peeking, thinking. There is no separate "worried" pose. See section 8 for how states map to poses.

### 2.3 Design gaps you must fill (reuse existing components, keep the same style)

- **Set credential screens for Pattern and Password** (only PIN is designed). Reuse the onboarding PIN layout and the lock screen pattern/password inputs in a "set + confirm" mode.
- **Per-app custom credential entry.** When the user picks PIN / Pattern / Password on `custom_lock_app_detail` and taps Save, show the same set + confirm screen for that app, then return.
- **Change default lock flow** from Settings: verify the current credential, choose a type, set + confirm.
- **Resume protection** needs no dialog; tapping it resumes immediately.

---

## 3. Assumptions (confirm with the owner when something contradicts them)

| # | Assumption | Why |
|---|---|---|
| A1 | Language **Kotlin**, UI **Jetpack Compose + Material 3** | Best way to get true Material You |
| A2 | **minSdk 26** (Android 8.0), **targetSdk / compileSdk 35** | Wide coverage. Dynamic color only exists on 12+, so lower versions use a fallback scheme |
| A3 | Application ID **`com.lockit.app`** | Placeholder. Owner can rename later |
| A4 | Debug-signed APKs are fine for testing | The owner sideloads from GitHub |
| A5 | "Immediately" means: lock again every time the app is opened after having left it. "2/5 minutes" means: after the user unlocked an app and left it, coming back within that window does **not** ask again | Standard app-lock behavior |
| A6 | Wrong attempts only show the error and shake. **No lockout, no intruder selfie, no fake crash** | Owner chose "nothing special" |
| A7 | Biometric is a shortcut available on every lock screen when the global switch is on | Every designed lock screen shows "Use fingerprint" |

---

## 4. Tech stack

- Kotlin 2.x, Android Gradle Plugin current stable, Gradle version catalog (`gradle/libs.versions.toml`), Kotlin DSL
- Jetpack Compose (BOM), Material 3 (`androidx.compose.material3`), Material Symbols Rounded (via the `material-icons-extended` rounded set, or bundled vector assets if an icon is missing)
- Navigation: `navigation-compose`, custom `ModalNavigationDrawer`
- DI: **Hilt**
- Persistence: **DataStore (Preferences)** for settings, **Room** for per-app rules
- Async: Kotlin Coroutines + Flow
- Biometrics: `androidx.biometric`
- Background: foreground service + `UsageStatsManager`; `AlarmManager` / `WorkManager` for resume timers
- Fonts (bundle the TTFs in `res/font`, do not rely on downloadable fonts): **Nunito** (display, headline, title, label), **Commissioner** (body), **Source Code Pro** (timer / mono)
- Tests: JUnit 4, MockK, Turbine, Compose UI tests, Robolectric where useful
- Static checks: ktlint or spotless, Android lint, detekt (all in CI)

---

## 5. Architecture: modules ("packages")

Multi-module Gradle project so each piece is a separate, testable package:

```
lock-it/
├─ app/                      # Application class, MainActivity, nav graph, Hilt wiring
├─ core/
│  ├─ designsystem/          # Theme, color schemes, typography, shapes, reusable M3 components, mascot composable
│  ├─ model/                 # Plain Kotlin models: LockType, Timeout, AppRule, ThemeMode, ProtectionState
│  ├─ data/                  # Room DB, DataStore, repositories, installed-apps source
│  ├─ security/              # Credential hashing + storage, biometric helper
│  └─ common/                # Utils, time formatting, dispatchers
├─ feature/
│  ├─ onboarding/
│  ├─ home/
│  ├─ apps/
│  ├─ customlock/
│  ├─ settings/
│  └─ lockscreen/            # LockActivity UI (PIN, pattern, password, biometric)
├─ engine/                   # Foreground service, foreground-app detection, relock logic, pause handling, boot receiver
├─ design/                   # The original Stitch zips, untouched (reference only, not a Gradle module)
├─ docs/                     # Per-step notes, test checklists, screenshots
├─ plan.md  roadmap.md  README.md  CHANGELOG.md
└─ .github/workflows/        # CI
```

Dependency rule: `feature/*` → `core/*`; `engine` → `core/*`; `app` → everything. Features never depend on each other. The lock decision logic (should this package be locked right now?) lives in pure Kotlin in `engine` with no Android imports so it is fully unit testable.

---

## 6. How the lock engine works

### 6.1 Permissions (these match the onboarding permissions screen)

| Permission | Why | How it's granted |
|---|---|---|
| **Usage access** (`PACKAGE_USAGE_STATS`) | Detect which app is in the foreground | Special access screen: `Settings.ACTION_USAGE_ACCESS_SETTINGS` |
| **Display over other apps** (`SYSTEM_ALERT_WINDOW`) | Lets Lock It start its lock screen from the background reliably (background activity launch is exempted when this is granted) | `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` |
| **Notifications** (`POST_NOTIFICATIONS`, Android 13+) | Foreground-service notification and pause timer | Runtime dialog |
| `FOREGROUND_SERVICE` + service type declaration | Keep the monitor alive | Manifest, with the `specialUse` type and the required property explaining why (Android 14+) |
| `USE_BIOMETRIC` | Fingerprint / face | Normal permission |
| `RECEIVE_BOOT_COMPLETED` | Restart after reboot | Normal permission |
| `<queries>` with a launcher intent | List launchable apps | Manifest `<queries>`. **Do not use `QUERY_ALL_PACKAGES`** |

The app must **not** request `INTERNET`.

The permissions screen reads real state: each row shows Enabled / Disabled from the actual system state, and re-checks on resume after the user comes back from system settings.

### 6.2 Foreground-app detection

- A foreground service (`ProtectionService`) polls `UsageStatsManager.queryEvents` every ~250–400 ms while the screen is on, looking for the latest `ACTIVITY_RESUMED` / `MOVE_TO_FOREGROUND` event. Stop polling while the screen is off to save battery.
- Keep the polling cheap: query only a small recent window, keep the last seen package in memory.
- Ignore Lock It itself, the system UI, and the launcher.

### 6.3 Decision logic (pure Kotlin, heavily tested)

On every foreground-package change, in order:

1. Protection **paused**? (`now < pausedUntil`, or paused indefinitely) → do nothing.
2. Package has a lock rule enabled? If not → do nothing.
3. Was the package unlocked recently? Compute the effective timeout (per-app override, else default). If `timeout == Immediately`, lock. Otherwise, if `now - lastLeftForegroundAt(package) < timeout`, do not lock. Else lock.
4. To lock: launch `LockActivity` with the target package name.

State kept per package: `lastUnlockedAt`, `lastLeftForegroundAt`. When a package leaves the foreground, record `lastLeftForegroundAt`. When it is unlocked, record `lastUnlockedAt`.

Edge cases that need tests: rapid app switching, the lock screen itself being the "foreground", device rotation, split-screen, an app that is open when protection is resumed, reboot while an app is unlocked (state resets, so lock).

### 6.4 The lock screen (`LockActivity`)

- Translucent, full-screen activity, `excludeFromRecents`, its own task affinity, `showWhenLocked`, secure window (`FLAG_SECURE`) so it is not captured in recents/screenshots.
- **Background blur** (matches the design): on Android 12+ use window blur-behind (`setBackgroundBlurRadius` / `blurBehindRadius`) so the locked app shows blurred behind the UI. On older versions, or when cross-window blur is disabled, fall back to a dark scrim over the surface color. Never take screenshots of other apps.
- Shows the target app's icon and name, then the input matching the **effective lock type** for that app (per-app override, else default).
- Biometric button shown when the global biometric switch is on and biometrics are enrolled. Auto-prompting the biometric sheet on open is on by default for apps whose lock type allows it.
- Wrong attempt: error color on the indicators, message ("Wrong PIN, try again" / "Wrong pattern" / "Wrong password"), shake animation, haptic tick. No lockout.
- Success: record `lastUnlockedAt`, finish the activity, the locked app is already underneath.
- Back press or leaving the lock screen without unlocking: send the user to the **home screen** (`Intent.ACTION_MAIN` + `CATEGORY_HOME`), never reveal the app.
- Footer text on PIN screen: "Protected by Lock It".

### 6.5 Pause protection

- Bottom sheet options: **5 minutes, 15 minutes, 1 hour, Until I turn it on**.
- Store `pausedUntil` (epoch millis, or a sentinel for indefinite) in DataStore. The decision logic reads it, so it works even if the UI is closed.
- A resume alarm (`AlarmManager` inexact or `WorkManager`) clears the pause; on boot and on service start, also re-evaluate (if `pausedUntil` already passed, resume).
- The notification shows the remaining time while paused. Home shows the same countdown.
- Pause does not delete anything: it only skips locking.

### 6.6 Resilience

- `BootReceiver` restarts the service if protection is on and onboarding is done.
- If the service gets killed, `START_STICKY` plus a check each time the app opens.
- Home shows the **unprotected** state when permissions are missing or the service is not running, with a **Fix now** action that opens the permissions checklist.
- Add an in-app note (Settings or the permissions screen) pointing to OEM battery settings (Xiaomi, Oppo, Vivo, Samsung, etc.) since aggressive killers are the #1 real-world failure. Keep it short and non-technical.

---

## 7. Data model

```kotlin
enum class LockType { PIN, PATTERN, PASSWORD }
enum class Timeout(val millis: Long) { IMMEDIATELY(0), TWO_MIN(120_000), FIVE_MIN(300_000) }
enum class ThemeMode { LIGHT, DARK, AMOLED }

// Room
@Entity AppRule(
  packageName: String (PK),
  locked: Boolean,
  customLockType: LockType?,        // null = use default
  customTimeout: Timeout?,          // null = use default
  customCredentialId: String?       // reference to a stored credential if customLockType != null
)
```

DataStore (Preferences): `onboardingDone`, `themeMode`, `biometricEnabled`, `defaultLockType`, `defaultTimeout` (default `TWO_MIN`), `protectionEnabled`, `pausedUntil`, `protectionStartedAt` (for the Home timer chip).

Credentials are **not** stored in Room/DataStore in plain form. See section 9.

The Apps page switch creates or updates an `AppRule` with `locked = true/false` and no custom values. The Custom Lock page edits `customLockType` / `customTimeout`. "Reset to default" sets both to null and removes the custom credential.

---

## 8. Mascot system

### 8.1 Assets

The mascot is a purple alien on a globe. The assets are inside the design zips:

- Pose PNGs are in `design/lock_it_1/stitch_lock_it_android_ui/mascot_pose_sheet_idle_storyboard/images/`. From the pose sheet order: `image_1` is the **launcher icon tile** (angry face on globe, rounded square), `image_2` happy, `image_3` sleepy, `image_4` waving, `image_5` celebrating, `image_6` stern, `image_7` thinking, `image_8` peeking. **Verify each by opening it** before naming.
- Cleaner, **transparent** cutouts exist for celebrating, stern, thinking, peeking in `design/lock_it_2/.../home_*_dark/images/image_1.png` (RGBA). Prefer those.
- **Happy, sleepy, waving have no transparency** in the exports (RGB). Produce transparent versions (background removal script, e.g. `rembg`, then manually check edges on both light and AMOLED black backgrounds). Some poses (sleepy, unprotected) exist only as base64 images embedded inside the `code.html` files; extract and decode them with a script.
- Write the extraction as a script in `tools/` and commit the result into `core/designsystem/src/main/res/drawable-nodpi/` as WebP (lossless, with alpha), named `mascot_happy.webp`, `mascot_sleepy.webp`, `mascot_waving.webp`, `mascot_celebrating.webp`, `mascot_stern.webp`, `mascot_peeking.webp`, `mascot_thinking.webp`. Keep each file small (target < 200 KB).
- The **launcher icon** is built from the icon tile: adaptive icon (foreground = mascot + globe, background = soft lavender from the design system) **plus a monochrome layer** for Android 13 themed icons.

### 8.2 Pose by state

| State / place | Pose |
|---|---|
| Home, protected (resting) | happy |
| Home, paused (resting) | sleepy |
| Home, unprotected / permissions missing | **peeking** (owner's decision; there is no "worried" pose) |
| Onboarding welcome | waving |
| Onboarding choose lock type, set lock, biometric, permissions | thinking |
| Onboarding done | celebrating |
| Lock screen, wrong attempt | stern (small badge) |
| Apps empty search | peeking |

### 8.3 `Mascot` composable and idle engine (in `core/designsystem`)

- API: `Mascot(restingPose: MascotPose, modifier, idleEnabled = true, onTap)`.
- Idle loop on Home, matching the storyboard: starting from the resting pose, every ~3 s run the next beat — blink → wave → yawn → peek → return to resting — then repeat. Only Home runs idle. Make beats data-driven (a list of `IdleBeat(pose, durationMs)`), so timings can be tuned in one place.
- Transitions: cross-fade between pose images plus a tiny scale/translate "spring" using the design system's motion tokens. **Animate only `transform` and `opacity`** equivalents (`graphicsLayer` alpha/scale/translation). Subtle continuous float (±4 dp, ~3 s loop) on the resting pose.
- A blink or yawn that has no dedicated image is done with transform tricks on the resting image (a quick squash for a blink, a slow scale-up and settle for a yawn). Do not invent new artwork.
- Tap = wave pose for ~1.2 s, then return to resting.
- Respect **reduce motion** (system animation scale = 0): show the resting pose only, no idle.
- Pause idle when the screen is not visible (lifecycle-aware) to save battery.
- State change (protected ↔ paused ↔ unprotected) crossfades the pose and the headline together.

Home copy: "Your apps are protected" + count line ("12 apps locked"); "Protection is paused"; "Your apps are not protected" with **Fix now**. Check each `home_*` design for exact strings. Sentence case everywhere.

---

## 9. Security design

- **Never store credentials in plain text.** For PIN, pattern, and password: derive a hash with **PBKDF2-HMAC-SHA256** (≥ 210,000 iterations; benchmark on a low-end device and tune), random 16-byte salt per credential. Pattern is serialized to a canonical string of node indices first.
- Keep the salted hash in a file or DataStore value that is **encrypted with an AES-GCM key held in the Android Keystore** (non-exportable). Do not use the deprecated `security-crypto` library.
- Compare with a constant-time check.
- Biometric uses `BiometricPrompt` with `BIOMETRIC_STRONG` (and device credential **not** allowed, since the app has its own credential). Treat biometric as a shortcut only; the app credential always works.
- `allowBackup="false"` and exclude everything in `dataExtractionRules`.
- No `INTERNET` permission, no analytics, no logging of credentials or package launch history beyond what the engine needs in memory.
- Mark the lock screen window secure (`FLAG_SECURE`).
- Rate limiting is intentionally not built (owner choice). Do not add a lockout.

---

## 10. Theming (strict Material You)

- Android 12+ (API 31+): `dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)`.
- **AMOLED**: start from the dynamic **dark** scheme, then override `background`, `surface`, and `surfaceDim` to pure `#000000`, and set the `surfaceContainer*` tiers to the near-black tinted values from the design system (`amoled-surface-container-low #0B0A10`, `…container #14121C`, `…high #1E1B28`, `…highest #282434`).
- Below Android 12 (or if the user's device has no dynamic color): use the **fallback static schemes** from the design system yaml (seed `#7C5DFA`, light / dark / amoled tokens). Generate the Kotlin color objects directly from those token tables.
- Theme mode comes from DataStore and applies instantly (no restart). Theme choice cards in Settings show a small preview of each mode.
- Shapes: 28 dp cards / sheets / drawer, 32 dp hero mascot container, full-pill buttons, chips, and active drawer indicator. Spacing and 48 dp touch targets from the design system.
- **No drop shadows.** Depth is tonal (`surface` → `surfaceContainerLow` → `…` → `…Highest`).
- Edge-to-edge, correct insets, status/navigation bar icon colors follow the theme.
- Motion tokens: state change 150 ms, surface enter 300 ms, surface exit 200 ms, with the cubic-bezier values from the design system.

---

## 11. Testing strategy

- **Unit tests (required for every step):** decision logic, timeout math, pause math, credential hashing and verification, pattern serialization, ViewModels (Turbine).
- **Compose UI tests:** each screen renders each state (Home ×3, Apps ×3, lock screen ×3 + wrong attempt), drawer open/close, onboarding flow end to end.
- **Screenshot tests (nice to have, Roborazzi or Paparazzi):** Home in Light / Dark / AMOLED to catch regressions.
- **Instrumented smoke test in CI** (emulator) from the engine step onwards: install, grant permissions via adb, launch a stub target app, assert the lock activity appears.
- **Manual test checklist** per release written to `docs/test-step-XX.md`, in plain language, so the owner can test on a real phone.
- CI must be green (lint + unit tests + assemble) before a step counts as done.

---

## 12. GitHub workflow (important)

- The owner will provide the repository. Use it as given; do not create a new one.
- **Commit identity:** use the git identity already configured for the repo/machine (the owner's). Do **not** change `user.name` / `user.email`, do **not** add bot authors, `Co-authored-by` trailers, or "generated by" lines in commits, PRs, README, or code comments. Everything appears as the owner's work.
- Branching: work on `main` directly unless the owner says otherwise. One focused commit (or a few) per roadmap step, using Conventional Commits (`feat:`, `fix:`, `chore:`, `docs:`, `test:`).
- **After every step:** build, run tests locally, `git push`, then tag the commit `step-XX` (e.g. `step-07`) and push the tag.
- **CI workflow** (`.github/workflows/build.yml`):
  - On every push to `main` and every PR: lint, unit tests, `assembleDebug`, upload the APK as a workflow artifact.
  - On a `step-*` or `v*` tag: build the **debug APK**, and publish a **GitHub Release** (pre-release for `step-*`) with the APK attached as `lock-it-step-XX-debug.apk`, plus release notes taken from `docs/test-step-XX.md`.
- **Stable signing:** debug builds from different CI runs get different debug keys by default, which breaks "install over the previous version" and wipes app data. Generate **one dedicated test keystore**, commit it as `app/test-debug.keystore` (debug use only, mark clearly as not secret), and configure the `debug` build type to use it. Then every APK updates in place.
- Keep `README.md` current: what the app is, how to download an APK from Releases, what permissions it asks for and why, and how to build locally.
- Never commit `local.properties` or any secrets. Add a proper `.gitignore`.

---

## 13. Out of scope (do not build)

Cloud sync, accounts, intruder selfie, fake crash screen, wrong-attempt lockout, quick-settings tile, auto-locking new installs, relock on screen-off toggle, sorting on the Apps page, uninstall protection / device admin, locking the Lock It app itself, ads, analytics, in-app purchases, Play Store release prep.

## 14. Definition of done (per step)

1. Matches the design for that step (compare with the `code.html` and tokens), in Light, Dark, and AMOLED where visible.
2. Unit tests added for logic; UI tests for screens.
3. Lint, unit tests, and `assembleDebug` pass locally and in CI.
4. Pushed to GitHub, tagged `step-XX`, release APK attached and downloadable.
5. `docs/test-step-XX.md` written (what to install, what to tap, what should happen).
6. `roadmap.md` checkboxes updated and `CHANGELOG.md` entry added.
7. A short summary posted to the owner: what changed, what to test, known issues.

## 15. Known risks to watch

- **OEM battery killers** stopping the service (document, guide the user, do not fight it with hacks).
- **Android 14/15 background activity launch limits** and foreground-service type rules. Verify on a real Android 14/15 device; the overlay permission is what keeps the lock launch reliable.
- **Latency:** polling can show the target app for a split second before the lock appears. Keep the poll interval low, make the lock activity start fast (no heavy composition on first frame), and keep a solid scrim as the first frame.
- Blur not available on some devices/ROMs → the scrim fallback must look intentional, not broken.
- Pattern and password variants are not fully designed → keep them visually consistent with the PIN design, and flag anything uncertain to the owner instead of guessing wildly.

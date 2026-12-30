# Step 08 — Manual Test Checklist

## What changed
- Added `AppIconCache` in `:core:data` (in-memory LRU cache, background loading on `Dispatchers.IO`) so scrolling 100+ apps stays smooth.
- Added reusable pill-shaped `LockItSearchBar` in `:core:designsystem` with clear button and IME search handling.
- Built the **Apps** screen in `:feature:apps` (`AppsScreen` & `AppsViewModel`) matching `apps_locked_unlocked` and `apps_empty_search_state`:
  - Top bar with drawer menu and `"Apps"` title (**no sort control**).
  - Live search bar (`"Search installed apps"`).
  - Filter chips: **All**, **Locked**, **Unlocked**.
  - Lazy app rows showing cached app icon, app name, and lock switch (persisting immediately to Room).
  - Empty search state featuring the peeking mascot, `"No apps found"`, matching query hint, and **Clear search** button.
  - Friendly empty filter states for **Locked** / **Unlocked** with **Show all apps**.
- Wired `AppsScreen` into `LockItNavShell`.
- Added unit tests in `AppsViewModelTest`.

## How to test
1. Download `lock-it-step-08-debug.apk` from the `step-08` GitHub Release and install it over `step-07`.
2. Open **Apps** from the Home top-bar Apps icon or the navigation drawer.
3. Scroll quickly through the full list of installed apps — confirm smooth scrolling and crisp app icons with no flicker.
4. Toggle 3 apps **ON** (locked). Close and reopen the app — confirm those 3 apps stay locked AND **Home** now shows `"3 apps locked"`.
5. Tap the **Locked** chip — confirm only those 3 apps appear. Tap **Unlocked** — confirm they disappear.
6. Type a partial app name in the search bar while on **Locked** — confirm search and filter combine live.
7. Type `"sketchpad"` (or a nonsense word) — confirm the peeking mascot empty state appears, then tap **Clear search**.
8. Check Light, Dark, and AMOLED themes via the debug Design preview.

## Expected result
- Search filters live alongside **All / Locked / Unlocked**.
- Switch toggles persist across app restarts and immediately update Home's locked count.
- Fast scrolling stays smooth with 100+ apps.
- No sort control appears anywhere on the Apps screen.

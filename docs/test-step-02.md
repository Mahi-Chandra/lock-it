# Step 02 — Manual Test Checklist

## What changed
- Added `ThemeMode`, `LockType`, and `Timeout` core models in `:core:model`.
- Implemented `LockItTheme` with **Light**, **Dark**, and **AMOLED** modes, Material You dynamic color on Android 12+, and fallback static tokens from the design system below Android 12.
- Added typography (**Nunito**, **Commissioner**, **Source Code Pro**), shapes (28/32 dp/pill), spacing tokens (48 dp touch targets), and motion specs.
- Built reusable Material 3 components with Compose previews: primary/tonal/icon buttons, filter chips, timeout chip group, app switch row, setting row, theme choice cards, lock type cards, modal bottom sheet, drawer items, timer chip, and status headline.
- Added a hidden **debug-only Design Preview screen** (excluded from release builds).

## How to test
1. Download `lock-it-step-02-debug.apk` from the `step-02` GitHub Release and install it over `step-01`.
2. Open **Lock It**.
3. Tap the **"Lock It"** text **5 times** to open the hidden **Design preview** screen.
4. Switch between **Light**, **Dark**, and **AMOLED** theme cards at the top.
5. Toggle **Dynamic color (Android 12+)** on and off to compare wallpaper colors vs. fallback tokens.
6. Scroll through and tap: buttons, **Open bottom sheet**, filter chips, timeout chips, app switch row, setting rows, lock type cards, and drawer items.
7. Tap the back button in the top left to close the preview.

## Expected result
- Updates in place cleanly over `step-01`.
- All three themes switch instantly; **AMOLED** uses a pure `#000000` background.
- Every control uses rounded pill/28 dp geometry with tonal depth (no drop shadows) and comfortable 48 dp touch targets.
- Timer chips use tabular monospace numerals (`Source Code Pro`).
- Bottom sheet opens smoothly with rounded top corners and a drag handle.

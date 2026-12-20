# Step 01 — Manual Test Checklist

## What changed
- Extracted all 7 transparent mascot poses (`happy`, `sleepy`, `waving`, `celebrating`, `stern`, `peeking`, `thinking`) as lossless WebP files under `core/designsystem/src/main/res/drawable-nodpi/`.
- Built the adaptive launcher icon (`foreground`, `background`, and Android 13+ `monochrome` layer) from the mascot icon tile and wired it into `AndroidManifest.xml`.
- Bundled static TTF fonts for **Nunito**, **Commissioner**, and **Source Code Pro**.
- Generated Kotlin color token objects (`LockItColorTokens`: Light, Dark, AMOLED) from the design system YAML.
- Added `tools/extract_assets.py` and `docs/assets.md`.

## How to test
1. Download `lock-it-step-01-debug.apk` from the `step-01` GitHub Release.
2. Install it **over** your existing `step-00` install (it should update in place without asking to uninstall).
3. Check the Lock It app icon on your home screen / app drawer.
4. *(Android 13+)* If you use **Themed icons**, verify the monochrome Lock It icon appears cleanly in your wallpaper palette.
5. Open **Lock It** and confirm it still launches cleanly to the placeholder `"Lock It"` screen.

## Expected result
- Updates in place cleanly over `step-00`.
- Launcher icon shows the Lock It mascot on the globe over soft lavender (`#E9E6FA`) with clean edges in circle/squircle/rounded shapes.
- Themed/monochrome icon renders clearly on Android 13+.
- App still launches without requesting any permissions.

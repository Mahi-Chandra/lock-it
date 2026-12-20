# Assets Inventory

All extracted and generated assets are produced reproducibly by `tools/extract_assets.py` from the untouched design archives in `design/lock_it_1/` and `design/lock_it_2/`.

## Mascot poses (`core/designsystem/src/main/res/drawable-nodpi/`)

All 7 poses are stored as lossless WebP with alpha transparency, trimmed with 6 px padding, max dimension 560 px, stray disconnected specks removed, and RGB zeroed under fully transparent pixels. Each pose was verified visually on both white (`#FFFFFF`) and pure black (`#000000`).

| Asset | Source | Production |
|---|---|---|
| `mascot_happy.webp` | `design/lock_it_1/stitch_lock_it_android_ui/home_protected_light/code.html` (`base64[0]`) | Decoded RGBA PNG, cleaned specks, trimmed, resized, saved as lossless WebP |
| `mascot_sleepy.webp` | `design/lock_it_1/stitch_lock_it_android_ui/home_paused_dark/code.html` (`base64[0]`) | Decoded RGBA PNG, cleaned specks, trimmed, resized, saved as lossless WebP |
| `mascot_waving.webp` | `design/lock_it_1/stitch_lock_it_android_ui/onboarding_welcome/code.html` (`base64[0]`) | Decoded RGBA PNG, cleaned specks, trimmed, resized, saved as lossless WebP |
| `mascot_celebrating.webp` | `design/lock_it_2/stitch_lock_it_android_ui/home_celebrating_dark/images/image_1.png` | Cleaned specks, trimmed, resized, saved as lossless WebP |
| `mascot_stern.webp` | `design/lock_it_2/stitch_lock_it_android_ui/home_stern_dark/images/image_1.png` | Cleaned specks + bottom ground-shadow matte rim, trimmed, resized, saved as lossless WebP |
| `mascot_thinking.webp` | `design/lock_it_2/stitch_lock_it_android_ui/home_thinking_dark/images/image_1.png` | Cleaned specks, trimmed, resized, saved as lossless WebP |
| `mascot_peeking.webp` | `design/lock_it_2/stitch_lock_it_android_ui/home_peeking_dark/images/image_1.png` | Cleaned specks, trimmed, resized, saved as lossless WebP |

> Note: `home_unprotected_amoled/code.html` also contains a separate worried-pose RGBA base64 image; per the owner's decision, the unprotected Home state uses `mascot_peeking.webp`, so only the 7 approved poses are bundled.

## Launcher icon (`app/src/main/res/`)

Built from `design/lock_it_1/stitch_lock_it_android_ui/mascot_pose_sheet_idle_storyboard/images/image_1.png`.

| Asset | Production |
|---|---|
| `values/ic_launcher_background.xml` | Median lavender color (`#E9E6FA`) sampled from the rounded-square tile background |
| `mipmap-xxxhdpi/ic_launcher_foreground.webp` | Flood-fill background removal, smoothed alpha edges, centered inside the 432×432 adaptive icon canvas |
| `mipmap-xxxhdpi/ic_launcher_monochrome.webp` | Alpha silhouette derived from the foreground layer with a symmetric face opening and solid eyes/mouth for Android 13+ themed icons |
| `mipmap-xxxhdpi/ic_launcher.webp` | 192×192 flattened fallback icon |
| `mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml` | Adaptive icon definitions referencing background, foreground, and monochrome layers |

## Bundled fonts (`core/designsystem/src/main/res/font/`)

Static TrueType fonts fetched from Google Fonts:

- **Nunito:** `nunito_semibold.ttf` (600), `nunito_bold.ttf` (700), `nunito_extrabold.ttf` (800)
- **Commissioner:** `commissioner_regular.ttf` (400), `commissioner_medium.ttf` (500)
- **Source Code Pro:** `source_code_pro_medium.ttf` (500), `source_code_pro_semibold.ttf` (600)

## Color tokens

- `core/designsystem/src/main/kotlin/com/lockit/core/designsystem/theme/LockItColorTokens.kt`
- Generated directly from the `colors:` YAML block in `design/lock_it_1/stitch_lock_it_android_ui/lock_it_material_you_design_system.md` (Light, Dark, and AMOLED palettes plus seed `#7C5DFA`).

# Changelog

All notable changes to Lock It will be documented in this file.

## [step-01] - 2026-12-20

### Added
- Reproducible extraction script `tools/extract_assets.py` and asset catalog `docs/assets.md`.
- 7 lossless transparent WebP mascot poses in `core/designsystem/src/main/res/drawable-nodpi/`.
- Adaptive launcher icon (lavender background `#E9E6FA`, mascot foreground, Android 13+ monochrome silhouette layer) wired into `app/src/main/AndroidManifest.xml`.
- Bundled static TTF fonts: Nunito (600/700/800), Commissioner (400/500), and Source Code Pro (500/600).
- Generated `LockItColorTokens` (Light, Dark, AMOLED) from the design system YAML plus unit tests in `ColorTokensTest`.
- Step 01 manual test checklist (`docs/test-step-01.md`).

## [step-00] - 2026-12-20

### Added
- Initial repository setup (`.gitignore`, `README.md`, `CHANGELOG.md`).
- Original UI design archives extracted untouched into `design/lock_it_1/` and `design/lock_it_2/`.
- Multi-module Gradle project (Kotlin DSL, version catalog `gradle/libs.versions.toml`, Compose BOM, Hilt + KSP).
- Placeholder `app` module showing the "Lock It" screen with edge-to-edge enabled and `allowBackup="false"`.
- Shared debug signing keystore (`app/test-debug.keystore`) wired to the `debug` build type.
- Spotless (ktlint) and Detekt static analysis configuration.
- GitHub Actions workflow (`.github/workflows/build.yml`) running checks, unit tests, lint, `assembleDebug`, artifact uploads, and pre-release APK publishing on `step-*` tags.
- Step 00 manual test checklist (`docs/test-step-00.md`).

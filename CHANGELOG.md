# Changelog

All notable changes to Lock It will be documented in this file.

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

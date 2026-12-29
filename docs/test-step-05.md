# Step 05 — Manual Test Checklist

## What changed
- Implemented credential security in `:core:security`:
  - `CredentialHasher`: PBKDF2-HMAC-SHA256 (210,000 iterations), random 16-byte salt per credential, constant-time comparison (`MessageDigest.isEqual`).
  - `PatternSerializer`: canonical pattern serialization and validation.
  - `AndroidKeystoreSecretCipher`: non-exportable AES-256-GCM key held in the Android Keystore (no deprecated `security-crypto` library).
  - `FileCredentialStore`: stores encrypted blobs under `noBackupFilesDir` with SHA-256 hashed filenames.
  - `CredentialManager`: set, verify, delete, and key-loss / tampering recovery (`VerifyResult.NEEDS_RESET`).
  - `BiometricHelper`: `BIOMETRIC_STRONG` availability check and `BiometricPrompt` wrapper (never falls back to device credential).
- Added `<uses-permission android:name="android.permission.USE_BIOMETRIC" />` in `AndroidManifest.xml`.
- Added unit tests covering correct/incorrect verify, different salts, plaintext absence, tampered storage, constant-time compare, pattern validation, and key-loss recovery.

## How to test
1. Step 05 adds the security library and unit tests; credential UI flows start in Step 06 (Onboarding).
2. Download `lock-it-step-05-debug.apk` from the `step-05` GitHub Release and install it over `step-04`.
3. Launch **Lock It** and confirm it opens normally and preserves your previously chosen theme.
4. Check **App info → Permissions** to verify no unexpected permissions (and no internet permission) appear.

## Expected result
- Updates in place cleanly over `step-04`.
- All unit tests pass locally and in GitHub Actions.
- App continues running cleanly with zero regressions.

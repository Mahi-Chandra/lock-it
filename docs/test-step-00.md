# Step 00 — Manual Test Checklist

## What changed
- Created the multi-module Android project skeleton and CI pipeline.
- Added the untouched design reference files under `design/`.
- Added a shared debug signing keystore so future builds update in place.
- Built a minimal placeholder app displaying **Lock It**.

## How to test
1. Open the GitHub Release for `step-00`.
2. Download `lock-it-step-00-debug.apk`.
3. Install the APK on your Android phone (Android 8.0 or newer; allow "Install unknown apps" if asked).
4. Open **Lock It** from your app drawer.

## Expected result
- The APK installs cleanly without errors.
- Launching the app opens a plain screen displaying the text **"Lock It"** centered on the screen.
- The app does not crash or ask for any permissions yet.
- App info shows no internet permission requested.

## Open confirmation needed
- Please confirm whether to keep the default application ID **`com.lockit.app`** or change it before Step 01.

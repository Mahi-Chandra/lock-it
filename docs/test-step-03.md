# Step 03 — Manual Test Checklist

## What changed
- Added reusable `LockItTopBar` component in `:core:designsystem`.
- Implemented the `ModalNavigationDrawer` navigation shell matching `home_side_panel`:
  - Drawer header with Lock It icon, title, and close (`X`) button.
  - Destinations: **Home**, **Apps**, **Custom Lock**, **Settings** with pill active indicator.
- Added `navigation-compose` `NavHost` with placeholder screens and smooth fade transitions.
- Added predictive back handling (`enableOnBackInvokedCallback="true"` and `BackHandler` to close an open drawer first) and edge-to-edge safe drawing insets.
- Debug-only **Design preview** screen remains available by tapping **"Lock It"** in the drawer header **5 times**.

## How to test
1. Download `lock-it-step-03-debug.apk` from the `step-03` GitHub Release and install it over `step-02`.
2. Open **Lock It**.
3. Open the side drawer using:
   - the hamburger menu button (top left), and
   - an edge swipe from the left side of the screen.
4. Close the drawer using:
   - the **X** button in the drawer header,
   - tapping the dimmed scrim outside the drawer,
   - swiping the drawer closed, and
   - pressing/swiping **Back**.
5. Navigate to **Home**, **Apps**, **Custom Lock**, and **Settings** from the drawer.
6. *(Debug check)* Open the drawer and tap **"Lock It"** 5 times to confirm the Design preview screen still opens.

## Expected result
- Updates in place cleanly over `step-02`.
- Drawer slides smoothly with rounded trailing corners and highlights the active item with a pill indicator.
- Every destination loads its placeholder screen with the hamburger button and matching title.
- Back closes the drawer first instead of exiting the app immediately.
- Content respects status bar, navigation bar, and display cutout insets cleanly.

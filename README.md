# 20•20•20 — Android overlay prototype

Open this directory in Android Studio or use JDK 21 and Android SDK 36.1 with Build Tools 36.1.0. Run `./gradlew assembleDebug lintDebug` and `./gradlew installDebug` with one authorized phone connected.

## OnePlus acceptance test (pending)

1. Open 20•20•20, choose Grant permission and return without granting. Confirm the explanation remains and no overlay appears.
2. Grant display access for 20•20•20. Return, tap Preview in 10 seconds and switch to a scrollable app.
3. Check that a single pill appears below the status bar. Start a scroll on the pill and tap a harmless control underneath. Verify both work and the pill disappears after four seconds. Repeat in landscape.
4. Repeat and turn the screen off during countdown and during display. Unlock and confirm no stale overlay. Revoke access through Manage display access and check the permission screen returns.

This one-shot preview runs in the app process. Android may suspend or terminate it in the background. Some apps suppress overlays or obscured touches. No service or recurring timer is included until physical validation.

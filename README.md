# EyeBreak · 20•20•20

**[Download EyeBreak v0.5 for Android](https://github.com/AB9-py/EyeBreak/releases/download/v0.5/EyeBreak-0.5.apk)** · Android 8+ · 9.5 MB · Debug build

EyeBreak is an offline Android app built with Kotlin and Jetpack Compose. Every 20 minutes of unlocked screen time, a small pill appears for four seconds with a playful prompt to look six metres away for 20 seconds.

## Getting started

On Android 8 or newer, grant **Display over other apps** and tap **Enable reminders**. Short locks pause the timer. A lock of at least 20 seconds starts a fresh interval on unlock. Stop reminders from the app or the quiet service notification.

Insights are off by default. The app never reads screen contents or tracks which apps you open.

## Build and test · v0.5

Use Android Studio or JDK 21 and Android SDK 36.1 with Build Tools 36.1.0. Run `./gradlew assembleDebug testDebugUnitTest lintDebug`. With one authorized phone connected, use `./gradlew installDebug`.

Normal mode requests a fresh interval if Android restarts the service after process loss. After a reboot or force stop, enable reminders again. Check the app countdown and last overlay request time to diagnose missed reminders. The specialUse service has not been submitted for Play review.

## Manual device checks

1. Update over the previous APK. Allow display access if needed. Allow notifications to see the quiet Stop control.
2. Choose **Test every 10 seconds** (debug only), then switch apps. Watch for two four-second pills ten seconds apart. Scroll through a pill.
3. Stop from the notification and wait 15 seconds. Verify no more pills and check that the app shows reminders off.
4. Restart the test. Lock after roughly six seconds and unlock five seconds later. Expect a pill about four seconds after unlocking. Repeat with a lock longer than 20 seconds and expect a full ten seconds after unlocking.
5. Turn the screen off while a pill is visible. Confirm it disappears. Stop inside the app. Revoke overlay access and verify the permission explanation returns.
6. Choose **Enable reminders** for normal 20-minute intervals. Check while reading or watching a video and after swiping the activity from Recents. Some apps block overlays or obscured touches.

## Optional insights
From Insights, turn on tracking. Only regular reminder sessions contribute. Daily totals cover today and the preceding 13 local dates, trimmed on load and recording. Session lengths are assigned to the day they end. Abrupt process loss can discard time since the last timer event. Turn off and clear insights to delete all totals. To check on device, compare a minute in test mode (no change) with a minute in normal mode, stop, reopen and check persistence, then clear.

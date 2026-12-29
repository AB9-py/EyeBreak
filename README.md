# 20•20•20 · Android 0.5

Use Android Studio or JDK 21 and Android SDK 36.1 with Build Tools 36.1.0. Run `./gradlew assembleDebug testDebugUnitTest lintDebug`. With one authorized phone connected, use `./gradlew installDebug`.

The original one-shot overlay worked on the OnePlus. This build adds a user-started foreground service, a single monotonic deadline and an optional notification Stop control. No usage history is saved. Normal mode requests a fresh interval if Android restarts the service after process loss. After a reboot or force stop, enable reminders again. Check the app countdown and last overlay request time to diagnose missed reminders. The specialUse service has not been submitted for Play review.

## OnePlus service checks (pending)

1. Update over the previous APK. Allow display access if needed. Allow notifications to see the quiet Stop control.
2. Choose **Test every 10 seconds** (debug only), then switch apps. Watch for two four-second pills ten seconds apart. Scroll through a pill.
3. Stop from the notification and wait 15 seconds. Verify no more pills and check that the app shows reminders off.
4. Restart the test. Lock after roughly six seconds and unlock five seconds later. Expect a pill about four seconds after unlocking. Repeat with a lock longer than 20 seconds and expect a full ten seconds after unlocking.
5. Turn the screen off while a pill is visible. Confirm it disappears. Stop inside the app. Revoke overlay access and verify the permission explanation returns.
6. Choose **Enable reminders** for normal 20-minute intervals. Check while reading or watching a video and after swiping the activity from Recents. Some apps block overlays or obscured touches.

## Optional insights
From Insights, turn on tracking. Only regular reminder sessions contribute. Daily totals cover today and the preceding 13 local dates, trimmed on load and recording. Session lengths are assigned to the day they end. Abrupt process loss can discard time since the last timer event. Turn off and clear insights to delete all totals. To check on device, compare a minute in test mode (no change) with a minute in normal mode, stop, reopen and check persistence, then clear.

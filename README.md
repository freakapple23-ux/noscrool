# Scroll Blocker

Android app that blocks **Instagram Reels** and **YouTube Shorts**. When either one opens, the app presses Back so you land on the normal home screen. Posts, stories, DMs and regular YouTube videos are untouched.

No login, no verification, no extra permissions, no third-party libraries.

## Build the APK

1. Install Android Studio and open the `ScrollBlocker` folder. Let Gradle sync.
2. Menu: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
3. The APK is at `app/build/outputs/apk/debug/app-debug.apk`. Copy it to your phone and install it.

(Release builds are also signed with the debug key, so they install without signature errors.)

## Turn it on (one time)

1. Open **Scroll Blocker** and tap **Open Accessibility settings**.
2. Find **Scroll Blocker** (under Installed / Downloaded apps) and switch it on.

### If the switch is greyed out ("Restricted setting")

Android 13+ restricts accessibility for apps installed from an APK file:

1. Long-press the app icon > **App info**.
2. Tap the **⋮** menu (top right) > **Allow restricted settings**.
3. Go back to Accessibility settings and switch it on.

## If it stops working after an Instagram/YouTube update

Those apps sometimes rename internal view IDs. Update the ID lists at the bottom of
`app/src/main/java/com/scrollblocker/app/ScrollBlockerService.kt`.
The "selected Reels / Shorts tab" check works as a backup in the meantime.

# Swim Check-in

A small Android app that sends a weekly local reminder for the lap-lane signup. It does not check or submit the signup automatically. Tapping the notification opens the saved SignUpGenius link in the browser.

## Run on Android

1. Open this repository as a project in Android Studio and allow Gradle sync.
2. Connect an Android phone with developer mode enabled, then run the `app` configuration.
3. In the app, set the weekly reminder day and phone-local time, then save.
4. Allow notifications and exact alarms when Android asks.
5. Update the saved signup link whenever the club posts a new weekly signup.

The app requires Android 8.0 (API 26) or newer. Reminder timing depends on Android's exact-alarm permission. After a reboot, the app reschedules the reminder when Android starts.

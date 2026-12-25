# Meridian

Meridian is a small Android calendar for important events, built with Kotlin, Jetpack Compose, Material 3, and Room. The repository also contains a framework-free three-page GitHub Pages site.

## Build and test

Use JDK 17 and Android SDK 35:

```sh
./gradlew testDebugUnitTest :app:assembleDebug
```

The GitHub Actions `verify` workflow runs the JVM tests and debug build on every push to the session branch. Signed preflight and release jobs are manually dispatched.

## Release

Set `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) and the permanent signing environment variables, then run:

```sh
./release.sh 1
```

The script refuses missing credentials, older versions, an unsigned APK, a package/version mismatch, a changed signing certificate, or an APK of 50 MB or more. It writes `app/release/meridian-v1.apk`, a Pages copy under `docs/downloads/`, and `docs/version.json`. The Actions `release` workflow commits those artifacts and deploys Pages only after the script and an emulator install succeed.

The release key and passwords are not stored in Git. Actions uses repository secrets when available and the `meridian-release-key-v1` cache entry as a fallback. Back up the keystore and its passwords together in a password manager or encrypted offline storage.

## Updates and reminders

The app reads the public GitHub contents API for `app/release`, compares numeric APK version codes, and validates package name, signing certificate, and a higher versionCode before opening Android's installer. It embeds no token.

Reminders use exact alarms where Android permits them and are rescheduled after boot, package replacement, clock changes, and time-zone changes. Swiping the app away does not cancel alarms. Force stop can cancel alarms on Android; Meridian does not claim to work after force stop.

## Site

The site is plain HTML, CSS, and JavaScript in `docs/`. It uses relative links, bundled IBM Plex Sans, real screenshots, and a static APK fallback if `version.json` cannot be fetched.

# Meridian progress

## Redesign session (`arena/3f62718c-meri`)
- **Start:** 2026-12-25 19:01:55 UTC
- **Baseline tag:** `pre-redesign-v3` on commit `11b973e` (pushed to origin before any edits)
- **Signing policy:** User explicitly requested not to sign APKs or create a key. Release scripts and workflows require the user's existing permanent key via environment variables / repository secrets and will never generate one.
- **Build & emulator environment:** Sandbox has no Java/Android SDK/Gradle/emulator locally; compilation, unit tests, instrumented tests, and emulator screenshot capture run via GitHub Actions (`verify.yml` and `preflight.yml`) using debug/test builds only.

### Step timestamps
- **Step 1 (Tag baseline, theme, ocean backdrop, fonts, icons, insets, fix dark-mode bugs):** started 19:01:55 UTC — ended 19:09 UTC (Inter fonts bundled from reference, deep ocean-blue volumetric rays + particle canvas, dark theme only, edge-to-edge transparent system bars + full insets, custom vector glyphs, removed `ThemeMode` / light theme / developer instant copy).
- **Step 2 (Home, HorizonOrb, FloatingNavBar, EditorScreen with real date/time pickers):** completed 19:09 UTC.
- **Step 3 (Month grid tab & Search tab with category filters & designed empty states):** completed 19:09 UTC.
- **Step 4 (Voice blob overlay with 14+ varied greetings & TTS, Home screen widget with Chronometer):** completed 19:09 UTC.
- **Step 5 (Website redesign in ocean-glass single-page layout + phone-framed screenshots, semantic versioning 2.0.0 updater/release scripts):** completed 19:09 UTC.
- **Step 6 (CI build, unit tests, emulator screenshot capture, visual inspection & polish):** started 19:09 UTC — ended 2026-12-25 19:44 UTC.
  - `verify.yml` run `51835106894` PASSED (JVM unit tests, debug APK, androidTest APK).
  - First emulator capture run `51836826369` produced real screenshots (`home`, `month`, `search`, `settings`, `voice-blob`) and caught narrow-screen layout bugs (greeting clipping, quick-add chip truncation, row text truncation, harsh vertical fill edge cutting across text, nav bar opacity, and VoiceBlob overlay dismissal in UI test).
  - Fixed all layout bugs in commit `8406443` (multiline greeting, compact `+30 sec`/`+10 min`/`+2 days` chips, feathered wash + slim bottom progress track + compact remaining/date formatting in `EventRow`, orb countdown contrast shadow, crisper square Month day highlight, more opaque floating nav pill, PNG magic validation in `.github/scripts/ci_capture.sh`).
  - Final `preflight.yml` run `51837682017` **PASSED** (4m59s): unit tests, APKs, `captureAllRedesignScreens` (all 7 PNGs at 320×640), and `tenSecondReminderFiresAfterTaskIsRemoved` all green. Screenshots committed by CI in `3490d4a` and visually inspected.
  - Website updated to exact `1 / 2` phone frame aspect ratio, accurate `+30 sec / +10 min / +2 days` copy, and `6.6 MB` v3 metadata. Removed obsolete `home-dark.png` and `home-light.png`.
- **Total redesign duration:** 42 minutes (19:01:55 UTC – 19:44 UTC, 2026-12-25).
- **Release status (updated 2026-12-25 20:21 UTC):** User generated a new local release keystore and saved it to GitHub Actions secrets (`MERIDIAN_KEYSTORE_BASE64`, `MERIDIAN_STORE_PASSWORD`, `MERIDIAN_KEY_PASSWORD`, `MERIDIAN_KEY_ALIAS`).
  - Added explicit `--allow-new-key` flag to `release.sh` (default off) and `allow_new_key` input to `.github/workflows/release.yml` (default `false`), plus un-ignored semver release APKs in `.gitignore`.
  - Release run `51842313555` **PASSED** (3m36s): signed & verified `meridian-2.0.0.apk` (`versionCode=4`, `7,135,511` bytes, SHA-256 `045bc4200f775ca03ac69378aa6889997ab0061c488b4cf9d726d263e1c18d6d`), committed both `app/release/meridian-2.0.0.apk` and `docs/downloads/meridian-2.0.0.apk` (`9ce9e12`), updated `docs/version.json`, tagged `v2.0.0`, and deployed `docs/` to GitHub Pages.
  - Intentionally published with `legacy_alias=false` so existing `v3` installations (old key) don't prompt an incompatible auto-update; future updates (`2.0.1+`) signed with the new key keep strict signature matching enabled.
- **Hotfix `2.0.1` (2026-12-25 20:39 UTC):**
  - Reproduced `meridian-2.0.0.apk` startup crash on Android 14 (API 34) in CI (`51843271211`): `NullPointerException: DecorView.getWindowInsetsController()` called from `SystemBars.showTransparent()` before `setContent()`.
  - Fixed in `MainActivity.kt` (`enableEdgeToEdge(...)` before `super.onCreate`, call `SystemBars.showTransparent(this)` after `setContent`) and `SystemBars.kt` (initialize `window.decorView`, post `window.insetsController` safely with `runCatching`).
  - Verified on API 34 in `preflight.yml` run `51843842142`: fresh default-prefs cold start (with `VoiceBlobOverlay` + `TextToSpeech` enabled) stayed alive (`pid=5843`) and all 7 screenshots captured cleanly. Also tuned Home greeting to `25.sp` / `maxLines = 3` so `"Good evening, Boss"` never clips on API 34 densities, and granted `POST_NOTIFICATIONS` in `ci_capture.sh`.
  - Release run `51844549368` **PASSED** (3m43s) with `allow_new_key=false` (verified signature matches `meridian-2.0.0.apk`): `meridian-2.0.1.apk` (`versionCode=5`, `7,135,515` bytes, SHA-256 `8dfe430b0a62b69bbd43d36b9e538d732d21beb665869365c0e4943540e3a1bd`), tagged `v2.0.1` (`8fa4aae`), committed in both `app/release/` and `docs/downloads/`, deployed to GitHub Pages.
  - Baseline tag `pre-redesign-v3` (`11b973e`) remains untouched on `origin`.
- **Release `2.1.0` (2026-12-25 21:20 UTC):**
  - Removed Home screen orb & quick-add buttons so the entire Home screen centers on `Upcoming` & `Past`.
  - Upgraded `GlassEventRow` with prominent `10.dp` liquid-filling progress bars (recessed glass track, gradient fill, specular gloss, ambient interior wash, crisp `%` label with zero date/repeat collision).
  - Disabled voice greeting blob by default (`UiState.blobEnabled = false`, `KEY_BLOB_ENABLED` default `false`; still toggleable in Settings).
  - Replaced Material 3 `DatePickerDialog` and overflowing `TimePicker` dial in `EditorScreen.kt` with custom ocean-glass full-width `CalendarPickerDialog` (stacked month/year header, `<`/`>`, `Today`, `-1 yr`/`+1 yr`, 7-column grid, today ring, selected pill) and `CustomTimePickerDialog` (tabular `HH:MM`, `+/-`, quick presets), plus compact header `Save` pill.
  - Verified on Android 14 (API 34) via `preflight.yml` run `51848117485`: **all instrumented tests PASSED** including custom event creation (`"Team offsite"` saved & visible on Home), `tenSecondReminderFiresAfterTaskIsRemoved`, fresh cold-start check (`pid=5054`), and updated screenshots.
  - Release run `51849234806` **PASSED** (3m39s) with `allow_new_key=false`, `legacy_alias=false`: `meridian-2.1.0.apk` (`versionCode=6`, `7,135,515` bytes, SHA-256 `5007b852df26331bcbfe4fbfb99ab2a08e2c656c5f263d780d427ca4f191d1e9`), tagged `v2.1.0` (`86641a2`), committed in both `app/release/` and `docs/downloads/`, deployed to GitHub Pages.
- **Hotfix `2.1.1` — In-app Install button fix (2026-12-25 21:42 UTC):**
  - Root cause: `AndroidManifest.xml` was missing `android.permission.REQUEST_INSTALL_PACKAGES` (required on Android 8.0+ / API 26+ for `ACTION_VIEW` APK installs), and `ApkInstaller.kt` did not check `canRequestPackageInstalls()` or attach `ClipData`.
  - Fixed `AndroidManifest.xml` (added `REQUEST_INSTALL_PACKAGES`), `ApkInstaller.kt` (added `InstallResult.NeedsPermission`, `canInstallPackages()`, `openInstallPermissionSettings()` redirecting to `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES`, `ClipData.newRawUri`, kept all signature/package/version checks intact), `UpdateChecker.kt` (clean stale temp APKs, `instanceFollowRedirects = true`, HTTP status in errors), `MeridianViewModel.kt` (`updateDownloading` guard + real error messages), and `HomeScreen.kt`/`SettingsScreen.kt` (`Downloading...` disabled button state).
  - Release run `51851792674` **PASSED** (3m20s) with `allow_new_key=false`, `legacy_alias=false`: `meridian-2.1.1.apk` (`versionCode=7`, `7,135,551` bytes, SHA-256 `f1af30aa6959b6e1787b32f56b3a14b73d0030b45831a7a9026b206ec5950723`), tagged `v2.1.1` (`b3b9f85`), committed in both `app/release/` and `docs/downloads/`, deployed to GitHub Pages.

---

## Previous session log (`arena/0c30efb9-meri`)
- Start: 2026-12-25 15:46:42 UTC. Hard stop: 18:46:42 UTC.
- Final publication: build-only run `51830006823` passed signing, verification, artifact commit, and Pages deployment with `device_checks=false`; v3 commit `f5f058c`. Live `version.json` reports versionCode 3 and `downloads/meridian-v3.apk`; both committed APK copies are 6,953,735 bytes with SHA-256 `07f542c0bd325e8a21b55837a0d80f2be009e1790fdf24d9566782b968e20920`.

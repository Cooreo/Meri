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
- **Release status:** Not signed or tagged as `v2.0.0` yet per user instruction not to create keys or sign APKs. Prepared `release.sh` (`chmod +x`, supports `4 2.0.0 --legacy-alias`) and `.github/workflows/release.yml` for signing with the owner's existing key. Baseline tag `pre-redesign-v3` (`11b973e`) is pushed to `origin`.

---

## Previous session log (`arena/0c30efb9-meri`)
- Start: 2026-12-25 15:46:42 UTC. Hard stop: 18:46:42 UTC.
- Final publication: build-only run `51830006823` passed signing, verification, artifact commit, and Pages deployment with `device_checks=false`; v3 commit `f5f058c`. Live `version.json` reports versionCode 3 and `downloads/meridian-v3.apk`; both committed APK copies are 6,953,735 bytes with SHA-256 `07f542c0bd325e8a21b55837a0d80f2be009e1790fdf24d9566782b968e20920`.

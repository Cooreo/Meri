# Meridian progress

- Start: 2026-12-25 15:46:42 UTC. Hard stop: 18:46:42 UTC.
- Branch: `arena/0c30efb9-meri`.
- The user authorized moving the build entirely to GitHub Actions at about 15:56 UTC. The sandbox itself still has no Java, Android SDK, Gradle, adb, or emulator; Google and Gradle distribution hosts are unreachable from the sandbox.
- Phase 0: the minimal signed release APK built and passed `apksigner` verification in Actions. The first API 35 emulator image timed out during boot; the workflow now uses a smaller API 29 image and explicit emulator options. Actions execution is available.
- Phase 1 complete at 2026-12-25 16:20 UTC: Actions run `51813183154` passed all JVM unit tests, the debug APK build, and Android-test compilation. Time logic, Room storage, Compose UI, reminders, backup, update checking, and the static site are implemented in source.
- Phase 2 in progress: the signed preflight job is being prepared to run release-variant emulator tests and capture dark/light screenshots for review.
- Time decisions: scheduled events store ISO local date, local time, and zone ID; quick events store an instant. Repeating lists show the next occurrence and the most recent previous occurrence, while non-repeating past events remain listed. An omitted date defaults to today in the editor.
- Backup decision: import merges decoded events as new rows rather than deleting existing data. Export and import use the system document picker.
- Packaging decision: canonical release APKs are in `app/release/`; the release script also copies them to `docs/downloads/` because Pages publishes the `docs` directory. These APKs are required in Git for the contents-API updater and website downloads.
- Signing decision: one permanent key is kept out of Git. Actions tries repository secrets and restores/saves an Actions cache entry named `meridian-release-key-v1`. A handoff artifact is produced only if secret storage fails. No passwords are committed.
- Release decision: `release.sh VERSION_CODE` requires signing environment variables and Android build-tools, runs tests, builds and verifies the signed APK, checks size/package/version/signature continuity, and updates `docs/version.json`. The Actions release workflow publishes only after those checks and an emulator install succeed.
- Verification still required: full unit test result, debug/release compile, emulator launch, screenshots in both themes, reminder/reboot/update tests, v1-to-v2 update with data intact, and live Pages/download checks.

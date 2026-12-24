# Project Progress

- **Last updated**: 2026-12-24 10:00
- **Current phase**: Release verified against the installed exercise information dialog build
- **Overall status**: Local build and tests passed, interactive checks pending

## 1. Current Focus and Next Actions
- [ ] Check the log information dialog and exercise controls on the updated device.

## 2. Done and Verified
- [x] Rebuilt with `bash ./gradlew :app:assembleRelease :app:testReleaseUnitTest --offline --console=plain --rerun-tasks`. All 99 tests passed. The unsigned APK matched the previous build byte for byte. All 224 entries matched the signed APK and v2/v3 signatures verified.
- [x] Wireless ADB pairing and in-place update succeeded with `adb install -r` at 2026-12-24 09:26. Verified unchanged first install time with dumpsys and identical SHA-256 of the installed base.apk and signed app-release.apk.
- [x] LogScreens.kt now shows suggestions, equipment, parts, previous performance and personal bests only in the info dialog. New records and current totals stay on the card. All 99 tests passed with `bash ./gradlew :app:assembleRelease :app:testReleaseUnitTest --offline --console=plain`, including two EntryInfoTest cases. Verified matching APK certificate, v2/v3 signatures, zipalign, ZIP integrity and dialog strings in DEX.
- [x] Exercise library, detail, training, editing and history built. All 97 tests passed with `bash ./gradlew :app:assembleRelease :app:testReleaseUnitTest --offline --console=plain`. Coverage includes all 232 catalog names, unit changes, historical defaults and JSON v1/v2.
- [x] Simulated migration 13 to 14 using SQLite with generated Room SQL. Verified schema defaults, unchanged prior weights, rename, custom delete retaining history, rest priority, step and distance rows.
- [x] Verified Release APK v2/v3 signatures, same test certificate, zipalign, ZIP integrity, bundled assets and new UI labels in DEX. Ran git diff --check.
- [x] Ran `bash ./gradlew :app:assembleRelease :app:testReleaseUnitTest --offline --console=plain` with 86 passing tests. Five new tests cover direct zero, short timers, independent outputs, errors and the two-tone waveform. Checked preview labels, Android audio/vibration classes and permissions in the signed APK.
- [x] Guided training, history, personal records, undo and backup preview built. All 81 tests passed with `bash ./gradlew :app:assembleRelease :app:testReleaseUnitTest --offline --console=plain`. Includes 11 new cases for progression, timing, blank sets, records and restores.
- [x] Ran generated Room queries against SQLite for previous sessions, supersets, placeholders, session timing, rollback on forced failure and multi-part restore ordering.
- [x] Signed with the existing Android test key. Verified v2/v3 signatures, certificate match, package flags and zipalign.
- [x] Rest timer auto-start, presets, pause, compact view and alert controls built. All 70 tests passed with `bash ./gradlew :app:assembleRelease :app:testReleaseUnitTest --offline --console=plain`, including 11 new timer cases.
- [x] Executed Room-generated roundCounts SQL in SQLite for 475 bundled entries and eight session / key isolation cases.
- [x] Shared 9 dp primary muscle dot in `MuscleMap.kt` used in the library, menu details, swap candidates, exercise selection, set configuration, logs, session summary, and progress. `bash ./gradlew :app:assembleRelease :app:testReleaseUnitTest --offline --console=plain` passed all 59 tests.
- [x] Ran the compiled primary muscle classifier on all 232 bundled exercises. All resolved, including five screenshot examples classified as legs. Blank and missing parts returned no group.
- [x] Previous custom menu changes passed Debug build and book source checks.

## 3. In Progress or Awaiting Verification
- [~] Check the info button, dialog scrolling and dismissal on Android, including after reordering.
- [~] Exercise detail, previews, new measurement controls, preferences and data migration need device verification.
- [~] Check both test buttons, natural and adjusted expiry, paused, silent and locked-screen behavior on hardware.
- [~] Verify guided training, edit/resume, summary, deletion undo, copy, import preview and recovery on Android.
- [~] Verify color dots, exercise replacement, manual menu creation and book loading on device.

## 4. Blockers and Key Decisions
- Room 14, seed 25, backup v2 reads v1. Plan A plank uses 30 seconds. Prior weights stay as totals. New paired weights use per-hand kg. 25 exercises have two pose diagrams, 207 use text cues. Execution timer excluded.
- The alarm stream controls timer volume. Preview buttons work independently without saving. Both natural expiry and subtracting to zero alert, skip stays silent.
- Guided sessions use existing timestamps and count elapsed time away from the screen. Only recorded rows count. Copy defaults to exercises only. Imports keep one local rollback snapshot in app_meta.
- Auto-start for today only. Supersets use the last exercise in each completed round. Zero skips, ranges use the low end, missing values use the saved duration. Sound and vibration default on, final three pulses off.
- Follow the exercise library's primary muscle classification. Omit dots for unknown parts.
- Synced upstream Kotlin change `f219dac`. The app uses top-level Kotlin compilerOptions targeting JVM 17. Release signing is manual. No GitHub Actions workflow is configured.

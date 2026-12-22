# Project Progress

- **Last updated**: 2026-12-22 12:03
- **Current phase**: Appearance settings and calendar
- **Overall status**: Debug build and calendar device checks passed

## 1. Current Focus and Next Actions
- No pending changes for this request.

## 2. Done and Verified
- [x] Removed the preset theme selector in `app/src/main/java/com/komugi/workout/ui/settings/SettingsScreen.kt` (verified with `./gradlew :app:assembleDebug --offline`).
- [x] Set the app's card, floating action button, dropdown menu, and button-hover shadow depth or offset to 2.5 dp. Reduced calendar week rows from 84 dp to 56 dp with compact stamps (verified with `./gradlew :app:assembleDebug --offline`).
- [x] Installed the Debug APK via ADB and confirmed 56 dp calendar rows and date selection on the device using UI Automator.

- [x] Bundled the Barlow Condensed font license (verified with `./gradlew :app:assembleDebug --offline`).

## 3. In Progress or Awaiting Verification

## 4. Blockers and Key Decisions
- RGB accent selection is the first setting. Existing theme preferences remain readable.
- Calendar columns fill the available width to keep the seven-day grid aligned.
- **Current blocker**: None.

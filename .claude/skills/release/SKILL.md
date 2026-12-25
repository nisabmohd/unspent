---
name: release
description: Cut an Unspent release — version bump, checks, baseline profile, changelog, tag, store assets. Use when asked to release, publish or prepare a version.
---

# Release

1. All boxes for the version ticked in `TODO.md`; `python3 tools/smoke.py` passes on an emulator.
2. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
3. Regenerate the baseline profile: `./gradlew :app:generateBaselineProfile`, commit it. If Gradle hangs at `connected…NonMinifiedReleaseAndroidTest` (several emulators running), install the
   `app/` and `baselineprofile/` nonMinifiedRelease APKs, run `am instrument` on `app.burrow.money.baselineprofile` yourself, pull
   `/sdcard/Android/media/app.burrow.money.baselineprofile/` and merge the three flavours' files.
4. Build release: `./gradlew :app:assemblePlayRelease :app:assembleFossRelease :app:bundlePlayRelease`. Check APK < 5 MB and the foss merged manifest has no INTERNET (play: only for Drive backup; github: Drive backup and the update check). The github APK must be named `unspent-<v>-github.apk` and listed in `SHA256SUMS.txt`: the in-app updater looks for both.
5. Copy outputs to `build/dist/v<version>/` (keep older versions).
6. Add a `## <version>` section to `CHANGELOG.md` ("- " lines become What's new) and `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (at most 500 characters).
   Logo changed? Edit `tools/unspent_mark.py` and run it, then `tools/widget_previews.py`, then step 8's `tools/capture.py`.
7. Commit, tag `v<version>`, push the tag: CI builds signed APKs, SHA-256 sums and the GitHub release.
8. Play: upload the AAB to the track; update screenshots (`python3 tools/capture.py` on the emulator: raw shots, store shots, feature graphic, fastlane and docs/screenshots; feature graphic in `release/feature-graphic-1024x500.png`), data safety (`release/data-safety.md`: nothing collected; optional Drive backup goes encrypted to the user's own Drive), and the SMS permission declaration if SMS capture is enabled for play.

# Releasing

Checklist to follow when the maintainer says **"Prepare for the next release."**

1. **Pick the next version.** Derive it from the last tag (for example `v0.2.4-dev` → `0.2.5-dev`). If the second number (the minor version) would change, ask the maintainer before doing it.
2. **Check the changelog covers every change** made since the last release in `CHANGELOG.md`.
3. **Rename `[Unreleased]`** to the next version with today's date (`## [0.2.5-dev] - YYYY-MM-DD`), following Keep a Changelog ordering. The heading must match the tag exactly: the release workflow looks it up by exact heading and silently falls back to `[Unreleased]` on a mismatch.
4. **Check the app version.** `appVersion` in `app/build.gradle.kts` must equal the next version. `versionName` must equal the tag without the leading `v` (`0.2.5-dev` ↔ `v0.2.5-dev`), and `versionCode` stays `1` until the first stable release.
5. **Verify the build:** `./gradlew assembleDebug testDebugUnitTest`.
6. **Move the changes to a new branch** named after the release version. Keep unrelated local changes (for example Gradle wrapper edits) out of it.
7. **Push only after explicit consent**, then wait for the maintainer to open and merge the PR.
8. **Tag** (unless told not to): create `vX.Y.Z-dev` on the merged `main` commit. Wait at least 2 minutes (up to 5 if the checks are slow) for CodeQL and Automatic Dependency Submission to finish, then push the tag after explicit consent.

Never push to `origin/main` or create/push a tag without explicit permission.

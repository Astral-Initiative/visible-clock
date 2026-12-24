# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-24

First stable release.

### Added

- Overlay clock with Auto / 12-hour / 24-hour format and an optional smaller AM/PM marker; the time, weekday and date lines can be reordered, resized, recolored or hidden individually, and the weekday and date can share one line (`WED 23` or `WED 23 DEC`).
- Clock size slider (0.5x-2.0x), text alignment (Auto, Left, Center, Right), edge snapping and draggable positioning, plus a Move Mode Quick Settings tile.
- Info screen with app details, source and license links, libraries and tooling, permissions and a logging toggle; collapsible settings cards and groups with remembered state.
- Backup and restore of all settings as a JSON file, with a selection dialog to restore individual settings, plus Android cloud backup and device transfer; a Reset to defaults action.
- Overlay recovery after reboot, app updates and secure apps.

### Changed

- Custom text color is picked from a color spectrum with shortcuts for recently used colors.
- First launch places the clock on the right edge, vertically centered; the default custom text color is `#10FE06`.
- `versionCode` increments to `2` for the first stable release (dev releases used `1`).

### Security

- The build tooling's Bouncy Castle family is pinned to 1.85 (CVE-2026-12860 / GHSA-cggx-vw4r-j93f). This affects only the Gradle build classpath, not the APK.

## [0.4.2-dev] - 2026-12-24

### Added

- A selection dialog when restoring a backup: choose individual settings to restore while ignoring others, with Select all / Select none and an option to reset settings not present in the backup.

### Changed

- Restoring a backup now clears and rewrites preferences in one transaction, so settings absent from an older backup return to their defaults instead of keeping stale values from the device.

### Fixed

- The logging setting takes effect immediately after a restore instead of waiting for the app or overlay to restart.

### Security

- Pinned the build tooling's Bouncy Castle family to 1.85 to resolve CVE-2026-12860 (GHSA-cggx-vw4r-j93f). This affects only the Gradle build classpath, not the APK.

## [0.4.1-dev] - 2026-12-24

### Added

- An info screen (the i button) with the app icon, author, source code, version and version code, package name, license, libraries and tooling, permissions and logging.
- The color picker remembers the last four used colors as quick shortcuts.
- Separate colors for the time, weekday and date lines.
- The order of the time, weekday and date lines can be changed.
- Per-line size sliders for the time, weekday and date, multiplied with the clock size.
- Each of the time, weekday and date lines can be hidden (at least one stays visible).
- Options to put the weekday and date on one line (`WED 23` or `WED 23 DEC`).

### Changed

- The custom text color is now picked from a color spectrum instead of a hex field.
- The settings screen is decluttered: sections are collapsible and remember their state, per-line options are grouped under Lines, and Appearance is split into Look and Clock.
- Group titles are larger, and the license name is visible without expanding its card.
- Links on the info screen ask for confirmation before opening instead of leaving the app on a single tap.

## [0.4.0-dev] - 2026-12-22

### Added

- Clock size slider (0.5x-2.0x) and a text alignment choice (Auto, Left, Center, Right) for the overlay.
- Edge snapping with an On/Off toggle: the clock animates to the nearest screen edge when released.
- A setting to hide the AM/PM marker; in 12-hour mode it is now drawn smaller than the time.
- Backup and restore of all settings as a JSON file, from the App settings card.
- A Reset action that restores every setting to its default value.
- The app's settings are included in Android's system backup and device transfer.

### Changed

- The overlay window now wraps the clock, so there is no invisible touch area, and move mode highlights exactly what can be dragged.
- Dragging follows the finger without jitter, can reach every screen edge, and is saved once released.
- The overlay settings are split into Overlay and Appearance cards, and About starts collapsed.
- On first launch the clock starts on the right edge, vertically centered.
- The default custom text color is now `#10FE06`.

### Fixed

- The 12-hour clock can reach the left screen edge like the 24-hour one.
- Switching the theme keeps the settings scroll position.

## [0.3.2-dev] - 2026-12-22

### Added

- A clock format setting for the overlay: Auto (follows the system 12/24-hour setting), 12-hour, or 24-hour.

### Changed

- The app now targets Android 17 (API 37).

## [0.3.1-dev] - 2026-12-22

### Added

- An adaptive launcher icon with a monochrome layer for themed icons, and a matching clock icon for the overlay notification.

### Changed

- The overlay text color is now a choice of Auto, Black/White or a custom hex color instead of a white-text switch, and the other toggles use On/Off buttons with the active option highlighted instead of switches.

### Fixed

- The overlay restarts automatically after an app update when it was running, instead of staying stopped until started manually.
- The overlay clock now leaves a small margin when scaled to the window, so the last digit and the weekday are no longer clipped at the minimum size.

## [0.3.0-dev] - 2026-12-21

### Added

- An About section at the top of the screen with the author credit and a clickable GitHub source-code link that offers to copy the URL or open it in a browser.
- An App settings section with a theme choice: Auto (follow the system), AMOLED, Dark or Light, applied immediately and remembered. The AMOLED option toggles between fixed true black and Auto AMOLED (true black only while the system is dark), and the selected option previews the colors of the theme it applies.
- The Developer section can be collapsed, and it starts expanded in dev builds and collapsed in stable builds; both About and Developer remember their expanded state.

### Changed

- Redesigned the main screen: each section is a rounded card and the settings are tappable rows with modern switches, grouped into Overlay settings, App settings and Developer.
- Moved the primary controls (overlay size and Start/Stop) into a bottom sheet so they are reachable one-handed on tall phones.
- The Start button now indicates when the overlay is running, and the Stop button is accent-filled while it is.

## [0.2.4-dev] - 2026-12-21

### Changed

- The overlay clock now runs as a foreground service with a persistent low-priority notification, so the system no longer stops it while the app is in the background (for example when the screen is locked).

### Removed

- Unused Bouncy Castle (`bcprov`, `bcpkix`), Guava, JDOM2, Commons Lang and Apache HttpClient dependencies, shrinking the debug APK from about 15.8 MB to 2.4 MB.

### Fixed

- The app now asks for the notification permission on Android 13+, so the foreground-service notification can be shown.
- The release workflow now attaches the draft release to the pushed tag, so the publish step can find it.

## [0.2.3-dev] - 2026-12-21

### Changed

- The release workflow now creates the GitHub release as a draft, uploads the APK, and only then publishes it. This is required because the repository enables immutable releases: assets cannot be uploaded after a release is published (and a published prerelease emits `release.published`, not `release.prereleased`).

### Fixed

- The clock no longer crashes on Android 13 when formatting the time (`NoSuchMethodError` from `ofInstant`).
- The clock text now scales down to fit very small overlay windows, so the date line is no longer clipped and the time no longer wraps at the 120dp minimum size.

## [0.2.2-dev] - 2026-12-21

_Skipped: no release was published for this version. Its tag was consumed by an immutable release whose APK upload failed, and GitHub never allows an immutable release's tag to be reused. The changes shipped in 0.2.3-dev._

## [0.2.1-dev] - 2026-12-21

### Added

- The overlay now starts automatically after a reboot (or a quick-boot/power-on broadcast on some devices) if it was running when the device restarted. It is only restored while the "Display over other apps" permission is still granted; pressing **Stop Overlay** clears the saved state so it stays off after the next reboot.
- **Start overlay after reboot** toggle (enabled by default) to control the auto-start behaviour.

### Deprecated

- The current toolchain (Gradle 9.8.2 with AGP 9.5.3) emits a deprecation warning because AGP internally calls `Configuration.setVisible(boolean)`, which is scheduled for removal in Gradle 11. A future update will move to the latest **stable** Gradle/AGP versions only; no preview releases will be used.

## [0.2.0-dev] - 2026-12-20

### Added

- Dependency upgrades: Bouncy Castle 1.85, Kotlin 2.4.20-Beta1, Guava 33.7.2-android, jose4j 0.9.6, JDOM2 2.0.6.1, Commons Lang 3.18.0, Apache HttpClient 4.5.13
- All critical and high severity Dependabot alerts resolved
- Debug and release builds verified with `./gradlew`
- All 7 unit tests passing
- Gradle/AGP deprecation documented (no preview versions used)

## [0.1.9-dev] - 2026-12-19

### Fixed

- Double-tapping the overlay to exit move mode now shows a brief on-screen message even when the app is in the background, and the Quick Settings tile turns off immediately because the preference is saved before the tile is refreshed.

## [0.1.8-dev] - 2026-12-19

### Added

- `CHANGELOG.md` following Keep a Changelog 1.1.0. Release workflows now read the matching changelog section and publish it, together with the signing fingerprint, as the GitHub Release body.

### Fixed

- The "Restore overlay after secure apps" setting is now read directly from saved preferences and also prevents overlay recreation after a service restart.
- The Quick Settings tile reads its state from saved preferences, and a state refresh is requested whenever move mode changes from the app or the overlay.
- Double-tapping the overlay to exit move mode now reliably shows the "Move mode off" toast.

## [0.1.7-dev] - 2026-12-19

### Added

- "Restore overlay after secure apps" switch, enabled by default, to control automatic re-adding of the overlay window after the system hides it.

### Fixed

- Quick Settings tile state is refreshed when move mode changes outside the tile.
- A toast is shown when double-tapping the overlay to leave move mode.

## [0.1.6-dev] - 2026-12-19

### Added

- Vector icon and `exported="true"` for the Quick Settings tile service so the Move Mode tile can be found and bound by the system.

### Fixed

- Release fingerprint extraction now prints diagnostic output, parses the `SHA-256` digest case-insensitively, and falls back to `keytool`.
- Corrected the signing certificate SHA-256 printed in the README.

## [0.1.5-dev] - 2026-12-19

### Added

- `Get APK` badge in the README linking to the releases page.
- Signing certificate SHA-256 is included in each generated GitHub Release.

### Changed

- Tags containing `-dev` now create prereleases and are not marked "Latest".

### Fixed

- Overlay permission dialog uses `ACTION_MANAGE_OVERLAY_PERMISSION` with a package URI and falls back to app-details/general settings.
- The in-app Move Mode switch updates live when move mode changes elsewhere.

## [0.1.4-dev] - 2026-12-19

### Added

- "White text (for dark mode)" switch for the overlay.
- Optional logging switch, enabled by default for `-dev` builds, with uncaught exception logging.
- AI-authorship banner and disclaimer in the README.

### Fixed

- Overlay window is non-focusable and non-modal, restoring soft-keyboard input and system gestures in apps below it.
- Double-tapping the overlay exits move mode without reopening the app.

## [0.1.3-dev] - 2026-12-19

### Added

- Explanation dialog before opening overlay permission settings.
- Optional logging with `VisibleClock` logcat tag.

### Fixed

- Crash on overlay start caused by reading preferences before the Service had a Context.

## [0.1.2-dev] - 2026-12-19

### Added

- CI signing of the release APK using repository secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).

## [0.1.1-dev] - 2026-12-19

### Fixed

- Gradle wrapper executable permission.

## [0.1.0-dev] - 2026-12-19

### Added

- Initial Visible Clock app: three-line overlay clock, start/stop controls, move mode, size controls, settings persistence, unit tests, README, and GitHub Actions workflow for debug artifacts and tagged releases.

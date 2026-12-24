# Visible Clock

>> ### Development is complete. There is nothing left to do.
> **Entirely AI-written project.** The code, fixes, tests, workflow, and documentation
> in this repository were written by an AI agent. See [Disclaimer](#disclaimer) below.

<div align="left">
   
<!-- 
[![Releases](https://github.com/zianrust/visible-clock/actions/workflows/release.yml/badge.svg)](https://github.com/zianrust/visible-clock/actions/workflows/release.yml)
-->

</div>
<div align="center">
   
 [![Android](https://img.shields.io/badge/Android-13(API_33)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com/)
   
[![Get APK](https://img.shields.io/badge/Get%20APK-Releases-brightgreen?style=for-the-badge)](https://github.com/zianrust/visible-clock/releases)
</div>


Visible Clock is a small, offline Android app that draws a clock overlay on top of
other apps. It shows the time (`15:49` in 24-hour mode, or `3:49 PM` in 12-hour
mode - Auto follows the system setting), the uppercase weekday abbreviation
(`MON`) and the date (`6 Apr 26`), each on its own line by default. The lines can
be reordered, hidden, resized and colored individually, or the weekday and date
can share one line (`MON 6` or `MON 6 APR`). The text color is configurable (Auto
follows the system light/dark mode, or pick any color from a spectrum) on a
transparent background.

## Requirements

- Android 13 (API 33) or newer
- JDK 17+ and Android SDK (compileSdk 37, build-tools) for command-line builds

## Setup and build

1. Open the repository in Android Studio, or build from the command line.
2. Point Gradle at your Android SDK, either with the `ANDROID_HOME` environment
   variable or by creating a `local.properties` file in the project root, e.g.:

   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```

   On Windows, use forward slashes (or escaped backslashes), for example
   `sdk.dir=E:/Android/Sdk`. `local.properties` is gitignored and is not committed.

Then build and test with the Gradle wrapper:

```
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/` and the release APK to
`app/build/outputs/apk/release/`. Dependencies are fetched from Google Maven and
Maven Central on the first build; afterwards the app itself needs no internet
access and declares no `INTERNET` permission.

## Using the app

### Starting and stopping

Open the app and press **Start overlay**. Press **Stop** in the app to remove it. The
overlay starts on the right edge, vertically centered (in portrait), and its last
position is remembered and restored the next time you start it. If the system
temporarily hides the overlay for a secure app (for example a banking app), it can
be automatically re-added when you leave that app. This is controlled by the
**Restore after secure apps** setting (On by default).

### About screen

The **i** button in the header opens the About screen. It shows the app icon, the
author, a link to the source code, the version name and version code, the package
name, the Unlicense (with its full text), the libraries and tooling used (the app
contains no third-party libraries), every permission the app requests with a short
explanation of its purpose, and the logging toggle. Links ask for confirmation
before opening.

### Auto-start after reboot

If the overlay was running when the device restarted, Visible Clock starts it again
automatically after boot. This also covers the quick-boot/power-on broadcasts some
manufacturers send instead of (or in addition to) `BOOT_COMPLETED`.

- The **Start after reboot** setting controls this behaviour and is On by default.
  Turn it off if you want the overlay to stay stopped after a reboot even when it was
  running before.
- The running state is saved when the overlay is successfully shown and cleared when
  you press **Stop** in the app, so an explicit stop is remembered across reboots.
- Auto-start only happens while the **Display over other apps** permission is still
  granted. If it was revoked, the overlay stays off after reboot; grant the permission
  and press **Start overlay** again.
- Auto-start does not reopen the app's settings screen or request permission at boot;
  it silently skips restoration when the state or permission does not allow it.
- Some manufacturers add their own *Auto-start* or battery-saving restriction for
  apps. If the overlay does not come back after a reboot on such a device, allow
  Visible Clock to auto-start (or disable battery optimisation for it) in the device
  settings.
- Updating the app also restarts the overlay when it was running, independently of
  the **Start after reboot** setting.

### Overlay permission

Drawing over other apps requires the `SYSTEM_ALERT_WINDOW` special-app permission.
Pressing **Start overlay** without it shows a short explanation and opens the standard
Android settings screen for overlay permission. Grant the permission for Visible
Clock and return to the app, then press **Start overlay** again. If you deny it, the
overlay will not be shown; you can grant it later under *Settings → Apps → Visible
Clock → Special app access → Display over other apps*.

### Move mode

- In normal mode the overlay has `FLAG_NOT_TOUCHABLE`: clicks and touches pass
  through to the app underneath. The window is also `FLAG_NOT_FOCUSABLE`, so the
  soft keyboard and system navigation gestures keep working in the app below.
- Enable **Move mode** in the app (On/Off) or with the Quick Settings tile to make
  the overlay accept touches, then drag it anywhere. The draggable area is
  highlighted while move mode is on.
- Dragging is bounded so the clock stays fully on screen, and **Snap to edges**
  (On by default) animates it to the nearest screen edge when you let go.
- **Double-tap the overlay in move mode to turn it off** - no need to reopen the
  app. A brief on-screen message confirms it, even when the app is in the
  background.
- The overlay window wraps the clock, so there is no invisible touch area around
  it. Position and move-mode state are saved locally.

### Appearance

The **Overlay**, **Appearance** and **App settings** cards can be collapsed, and
each remembers its state. Appearance is split into **Look** and **Clock** groups.
The per-line options live in a collapsible **Lines** group.

Under **Appearance → Look**:

- **Text color:** Auto (follows the light/dark system theme), Black/White (one pill
  that swaps between them), or Custom - a spectrum picker (saturation/value square
  and hue bar) that also offers the last four used colors.
- **Lines:** separate colors for the time, weekday and date; the top-to-bottom line
  order (tap a pill to cycle it); which lines are visible; a day/date line choice
  (separate lines, `WED 23` or `WED 23 DEC`); and per-line size sliders that
  multiply with the clock size.

Under **Appearance → Clock**:

- **Clock format:** Auto (follows the system 12/24-hour setting), 12 (with AM/PM),
  or 24.
- **AM/PM marker:** show or hide the marker in 12-hour mode; it is drawn smaller
  than the time.
- **Text alignment:** one pill cycling Auto, Left, Center and Right. Auto follows
  the clock's position on screen.
- **Clock size:** a slider from 0.5x to 2.0x that scales all three lines; the
  overlay shrinks automatically if the clock would not fit the screen.

The app's own appearance is set under **App settings → Theme**: **Auto** follows
the system, **Dark** and **Light** force one mode, and **AMOLED** uses true black.
Tapping **AMOLED** again switches between fixed true black and **Auto AMOLED**
(true black only while the system is dark). The theme is applied immediately and
remembered between launches.

**Backup** under **App settings** saves every setting to a JSON file through the
system file picker, and **Restore** loads one back with a dialog to choose which
saved settings to apply (unselected settings stay as they are). The running overlay
picks the restored settings up, including the clock position. The settings are also
included in Android's own cloud backup and device transfer.

### Logging

The app has an **Enable logging** setting (On/Off) on the info screen. It is
enabled by default when the build's `versionName` ends with `-dev` (for example
`0.1.0-dev`) and is off by default for stable releases. The setting is remembered
between launches. Logs use the `VisibleClock` tag and can be read with:

```
adb logcat -s VisibleClock
```

They cover permission state, overlay start/stop, window creation failures, taps in
move mode, and any uncaught exception (with stack trace).

### Quick Settings tile

A **Move Mode** Quick Settings tile is also provided as an alternative to the in-app
setting. Android does not add custom tiles automatically: to use it, open Quick
Settings, choose *Edit tiles* (or the pencil/edit button), and add **Move Mode** from
the available tiles (you can use the search field). Then tap the tile to toggle move
mode on and off. The in-app setting always works regardless of whether you add the
tile. The tile state also follows changes made from the app or by double-tapping the
overlay.

## Signing certificate

Release APKs are signed with this certificate SHA-256 fingerprint:

```
77:64:13:06:4E:2E:1F:46:AC:1F:D5:9E:B1:FF:8F:F6:65:B8:7C:BF:C4:58:83:1A:81:12:E7:BA:D8:0D:95:5C
```

The release workflow also prints this fingerprint on every generated release page.
You can verify a downloaded APK with:

```
apksigner verify --print-certs app-release.apk
```

## Disclaimer

This project — including the original implementation and subsequent fixes — was
written entirely by an AI agent. It is provided as-is, without warranty of any kind.
The repository owner has not independently verified every change and shall not be
held responsible for anything resulting from its use, including but not limited to
data loss, device issues, security problems, or other damages. Use it at your own
risk.

## Continuous integration

`.github/workflows/release.yml`:

- `workflow_dispatch`: builds a debug APK and uploads it as a workflow artifact.
- Pushing a version tag such as `v0.1.0-dev`: builds a **signed** release APK and
  publishes a GitHub Release with the APK attached, so it can be downloaded directly
  from the release page. The release job decodes the `KEYSTORE_BASE64` secret into a
  temporary keystore and uses the `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`
  secrets to sign the APK; the job fails if the APK is unsigned.

Ordinary branch pushes do not create releases. The release job is the only job with
`contents: write` permission.

## Roadmap

Planned ideas are tracked in [ROADMAP.md](ROADMAP.md).

## License
 This project is entirely AI-generated and is released under the Unlicense.

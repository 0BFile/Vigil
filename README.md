<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" width="132" alt="Vigil icon" />

# Vigil

**Awake while you sleep.**

Turn an Android device into a local-first watchdog camera and alert terminal

`Android 10+ (API 29)` · `Kotlin` · `Jetpack Compose` · `CameraX` · `1.0beta (219)`

<p><a href="README_ZH.md">Chinese</a> · English</p>

</div>

---

## Overview

**Vigil** is a local-first Android monitoring and alerting app. It uses the device's camera, microphone, accelerometer and system state to record and monitor continuously while locked or in the background, and executes alert actions by "when… if… then…" rules.

All videos, audio, events and settings stay on the device by default. The app contains no advertising or analytics SDKs and does not request all-files access or accessibility permissions.

> **Usage notice**: Use this app only on premises you own or are explicitly authorised to monitor. Covert recording, voyeurism, stalking or any unlawful use is strictly prohibited. See the Terms of Service and Privacy Policy in the app for details.

## Features

### Recording & storage
- CameraX video and audio capture, front/rear camera switching, resolution and frame-rate range settings
- Recording frame-skip and "triggered frame-skip", with trigger hold time and optional frame-rate switching on trigger (off by default)
- Automatic segmentation by duration and file size, cyclic overwrite pruning of oldest segments, maximum recording time
- Timestamp watermark (overlaid / white background black text / black background white text, burned into the video)
- File naming: preset format or custom placeholders (`YYYY/yyyy`, `MM`, `DD`, `HH`, `mm`, `SS`, `E`, `p`, `Length`, etc.)
- Storage locations: default system gallery folders, app-internal folders, system file picker (SAF) custom folders, SMB/CIFS network storage
- "Hide from gallery" writes `.nomedia` in app-internal or writable SAF folders; public folders are validated and the app guides you to pick a SAF folder
- Separate audio/video storage and implicit audio recording

### Monitoring & detection
- **Frame change**: grayscale comparison on the selected region
- **Human detection**: on-device ML Kit Pose Detection based on keypoint count and duration
- **Sound above threshold**: microphone dB detection
- **Device movement**: accelerometer detection
- **Monitoring area**: drag to select the monitored region on a dedicated page, with "Restore default"
- **Auto torch**: switches according to the ambient-light sensor (on in low light / off when bright, with hysteresis) and briefly exempts frame-change and human triggers after changes
- Auto frame-drop when hot (switchable)

### Alerts & rules
- Three modes: **Off / Global / Mapping**
- Mapping cards with "when (any trigger)… if (all/any condition)… then (run in order)" and time-range conditions
- Presets: quickly switch between trigger/action/threshold sets and import mapping cards in bulk
- System triggers: IP monitoring (ping), power connected/disconnected, battery low/high, Bluetooth disconnected, network lost/on, device input, recording duration reached
- Alert actions: notification, flashlight, play selected audio, ringtone, curl/wget request, send SMS, place call, stop recording, enter/exit black screen, screen brightness, wait X seconds
- 800 ms debounce, condition latch window and per-card threshold filtering

### History & playback
- Indexes recordings from the system gallery, app-internal storage and SAF folders, with thumbnails, search, 6 sort modes, filters, multi-select delete and sharing
- Player: seek, playback speed, loop, remember position, fullscreen, event-range overlay
- Event list: time format, date dividers, type icons, search/filter/sort and CSV export
- Automatically matches recording segments, events and location records

### Experience & security
- Material 3 + Jetpack Compose, light / dark / system theme
- Simplified Chinese and English UI and documentation
- Navigation Compose predictive back, dedicated monitoring-area page, dropdown settings
- First-launch onboarding, in-app help and full document centre
- Permission centre (14 permissions and battery-optimisation whitelist checked on-device by the app)
- Biometric app lock, black-screen overlay, picture-in-picture, transparent overlay keep-alive, debug mode
- Transparent vector adaptive icon and Android 13 monochrome themed icon

## Tech stack

| Category | Components |
| --- | --- |
| Language & build | Kotlin 2.3.21, AGP 9.3.1, Gradle 9.5.0, KSP 2.3.11 |
| UI | Jetpack Compose (BOM 2026.08.00), Material 3, Navigation Compose 2.10.2 |
| Camera & recording | CameraX 1.6.1 (Camera2 / Lifecycle / Video / Effects) |
| On-device detection | Google ML Kit Pose Detection 18.0.0-beta5 (on-device inference) |
| Data storage | DataStore Preferences 1.1.1, Room 2.8.4, DocumentFile 1.0.1 |
| Network storage | jcifs-ng 2.1.10 (SMB/CIFS) |
| Minimum OS | Android 10 (API 29), targetSdk / compileSdk 37 |
| ABI | arm64-v8a |

## Project structure

```text
app/src/main/
├─ java/oarc/vigil/
│  ├─ camera/        CameraManager, FrameAnalyzer, Recorder
│  ├─ data/          SettingsRepository (DataStore), mapping/preset models, db (Room)
│  ├─ rule/          AlertEngine, MappingRuleEngine, SystemTriggerMonitor, ThermalMonitor, ActionExecutors
│  ├─ sensor/        AudioMonitor, AccelMonitor
│  ├─ service/       MonitorStateBus, OverlayWindowHelper
│  ├─ ui/            Compose screens: preview / settings / history / help / onboarding / overlay / docs / theme / i18n
│  └─ utils/         FileHelper, StorageAccess, RecordEventLogger, EventSink, SmbUploader, LocationSampler, etc.
├─ res/              Vector adaptive icon, Chinese/English strings, themes, backup rules
├─ assets/           User manual, privacy policy, terms of service, open-source notices (Chinese / English)
└─ AndroidManifest.xml

markdown/            User manual and privacy/terms copies, icon sources and development docs
gradle/              Gradle Wrapper and version catalog (libs.versions.toml)
```

## Build & run

### Requirements
- Android Studio with compileSdk 37 support
- JDK 17 or newer
- Android SDK Platform 37 and Build-Tools
- Optional: an Android 10+ arm64-v8a device for camera and sensor features

### Build Debug APK

```bash
# Windows
.\gradlew.bat :app:assembleDebug --console=plain

# macOS / Linux
./gradlew :app:assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> Make sure `local.properties` (not tracked by Git) points `sdk.dir` to your Android SDK, or sync the project in Android Studio.

## Permissions & privacy

- **Local-first**: videos, audio, events and settings are stored on-device by default and are not uploaded to developer servers.
- **Camera / microphone**: preview, recording, frame and sound detection.
- **Photos/media read access**: reading system-gallery videos and audio in History; custom folders are accessed only through SAF authorisation.
- **Notifications / location / SMS / phone**: used only when the corresponding alerts or location recording are enabled.
- **Nearby devices (Bluetooth) / network**: Bluetooth-disconnect trigger, IP monitoring, curl/wget and SMB.
- **Display over other apps / foreground services / wake lock**: black-screen overlay, floating or transparent overlay keep-alive; no accessibility permissions are used.
- The app does not request `MANAGE_EXTERNAL_STORAGE` (all-files access).
- Detection results are for reference only and must not be the sole basis for security, safety, medical or legal decisions.

See: [Privacy Policy](app/src/main/assets/privacy_en.html) · [Terms of Service](app/src/main/assets/terms_en.html) · [Open-source notices](app/src/main/assets/licenses_en.html)

## Documentation

- [User Manual (English)](markdown/user-manual-en.md)
- [User Manual (Chinese)](markdown/user-manual.md)
- In app: `Settings → About → Help / Privacy Policy & Terms`
- Bundled document sources: `app/src/main/assets/`

## Testing & quality

```bash
# Unit tests
./gradlew :app:testDebugUnitTest

# Instrumented tests on a connected device/emulator
./gradlew :app:connectedDebugAndroidTest
```

This is `1.0beta`; Debug builds and basic unit tests pass, while automated testing and CI are still being expanded. Reproducible issues and PRs are welcome.

### Known limitations & roadmap
- The variable-value condition in mapping cards ("if") is not implemented yet and is always false in this version.
- Long-running background/lock-screen recording depends on vendor power-saving policies, overlay and battery whitelist settings and may vary across devices.
- History currently scans the media store and recording logs on load; index/thumbnail caching can be added for large libraries.
- Frame analysis converts and scales bitmaps per frame; buffer reuse and fewer copies can reduce CPU and memory pressure.
- Planned: unit tests for the rule engine and file naming/storage logic, regression tests for mapping cards and alert chains, and multi-device background stability and battery tests.

## Contributing

1. Fork the repository and create a feature branch.
2. Follow the existing code style and avoid committing `.idea/`, build outputs or scripts containing personal paths.
3. Run `:app:assembleDebug` and `:app:testDebugUnitTest` before submitting.
4. Describe the change, test method and impact in your PR.

## Acknowledgements & license

This project is licensed under the [MIT + No Capture License (MITNC-1.1)](LICENSE), the current version of the [MIT-No Claude / MITNC license](https://github.com/the-shop/mitnc) (frozen v1.0: `MITNC-1.0`). It is a source-available license, not OSI Open Source; see [LICENSE](LICENSE) for the full terms.

This app uses AndroidX / Jetpack, Jetpack Compose, CameraX, Room, DataStore, Navigation Compose, Google ML Kit, jcifs-ng and other open-source or third-party components. See [Open-source notices](app/src/main/assets/licenses_en.html) for the full list and licenses.

> Application ID: `oarc.vigil`; default media folders: `Movies/SleepyMonitor` / `Recordings/SleepyMonitor` keep their legacy names for recording compatibility.

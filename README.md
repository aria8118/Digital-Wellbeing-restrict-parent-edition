# Digital Wellbeing

A monochrome dark-theme Android screen time and usage monitor built with **Kotlin** and **Jetpack Compose**, powered by real device telemetry from Android's `UsageStatsManager` with built-in local usage calibration controls.

![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue)

---

## Features

- **Real Device Usage Tracking** — Reads actual daily screen time, app launches, and device unlocks using Android's `UsageStatsManager` (`queryEvents` with `INTERVAL_DAILY` fallback).
- **Live Notification Counting** — Optional `NotificationListenerService` records real notification totals per app per day on-device.
- **Dashboard & Monochrome Donut Chart** — Displays today's total screen time, top-app breakdown ring chart, daily Unlocks and Notifications cards, and quick-access disconnect tools.
- **App Activity Details & Weekly Bar Chart** — Interactive Sunday–Saturday chart with dynamic Y-axis scaling, day-by-day navigation, metric switching (*Screen time*, *Notifications received*, *Times opened*), and real app icons.
- **Disconnect Tools** — Configure per-app daily timers (hourglass icon), Bedtime mode schedules, and Focus mode app lists persisted locally with Jetpack DataStore.
- **Hidden Calibration Settings** — Discreet per-day, per-app hours/minutes editor that seamlessly updates the donut chart, weekly bar chart, daily totals, and app list—plus a one-tap reset back to real measured usage.

---

## Hidden Calibration Settings

No calibration controls appear on the standard Digital Wellbeing screens. To open **Usage Calibration**:

1. **Tap the `"Digital Wellbeing"` (or `"App activity details"`) title 5 times quickly**, **or**
2. **Long-press the total duration text** inside the donut chart or on the App Activity Details screen.

From the calibration sheet, you can:
- Toggle custom overrides on or off globally.
- Pick any day of the week and adjust each app's displayed hours and minutes (`-1h`, `-15m`, `+15m`, `+1h`, or exact values).
- Hide specific apps or add installed apps / custom web domains.
- Adjust daily Unlocks and Notifications counters.
- Reset a single app, a single day, or all overrides back to real usage data.

---

## Permissions & Privacy

All usage data, timers, and calibration preferences stay **100% on-device**—the app makes no network requests and collects no telemetry.

| Permission / Service | Purpose | Required |
| --- | --- | --- |
| `PACKAGE_USAGE_STATS` | Reads real screen time, app opens, and unlock counts from Android | Yes (granted in System Settings) |
| `NotificationListenerService` | Counts real daily notifications per app | Optional |
| Launcher `<queries>` filter | Resolves installed app names and icons without `QUERY_ALL_PACKAGES` | Automatic |

---

## Tech Stack & Architecture

- **UI**: Jetpack Compose, Material 3 (dark monochrome theme), Navigation Compose, custom `Canvas` Donut & Weekly Bar charts
- **Architecture**: MVVM (`AndroidViewModel` + `StateFlow` + `Flow.combine`)
- **System APIs**: `UsageStatsManager`, `AppOpsManager`, `PackageManager`, `NotificationListenerService`
- **Local Persistence**: Jetpack DataStore Preferences (`androidx.datastore:datastore-preferences`)
- **Concurrency**: Kotlin Coroutines & Flow

```text
app/src/main/java/com/example/
├── MainActivity.kt                      # Edge-to-edge host & Navigation Compose routes
├── data/
│   ├── UsageModels.kt                   # Domain models, override configs & formatters
│   ├── UsageStatsRepository.kt          # Real UsageStatsManager & PackageManager integration
│   ├── UsageNotificationListenerService.kt
│   └── SettingsDataStore.kt             # Local persistence for overrides, timers & modes
├── viewmodel/
│   └── DigitalWellbeingViewModel.kt     # Reactive merge of real telemetry & overrides
└── ui/
    ├── theme/                           # Monochrome dark color tokens & bundled typography
    ├── components/                      # DonutChart, WeeklyBarChart, Timer/Bedtime/Focus dialogs
    └── screens/                         # DashboardScreen, AppActivityDetailsScreen, HiddenSettingsSheet
```

---

## Building Locally

### Prerequisites
- JDK 17+
- Android SDK (API 36)

### Build Debug APK
```bash
./gradlew :app:assembleDebug
```

### Build Signed Release APK
Set your keystore environment variables and assemble the release build:
```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your_store_password"
export KEY_PASSWORD="your_key_password"
./gradlew :app:assembleRelease
```
The APK is output to `app/build/outputs/apk/release/app-release.apk`.

---

## Publishing a Release APK on GitHub

This repository includes an automated GitHub Actions workflow (`.github/workflows/release-apk.yml`):

1. Open the **Actions** tab in your GitHub repository.
2. Select **Build and Release APK** and click **Run workflow** (or push a Git tag such as `v1.0.0`).
3. GitHub automatically builds and attaches `DigitalWellbeing-release.apk` under **Releases**.

> **Optional Permanent Signing Key:** To sign releases with your own consistent keystore, add `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` under **Settings → Secrets and variables → Actions**. If omitted, the workflow generates a signing key automatically so every release APK is immediately installable.

---

## License

This project is licensed under the [MIT License](LICENSE).

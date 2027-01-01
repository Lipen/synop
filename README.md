# Weather

> A quiet, offline-first weather app for Saint Petersburg.
> No ads. No accounts. No tracking. Just the weather, always at hand.

## What it is

Open the app and know within a second what to wear and whether to take an umbrella.
One snapshot drives the app, the home screen widget and the status bar notification, so the numbers never disagree.

| | |
|---|---|
| **Forecast** | Current conditions, 48 hours hourly, 5 days daily |
| **Details** | Wind, direction and gusts; pressure; humidity and dew point; cloud cover; precipitation and probability |
| **Surfaces** | Home screen widget in 2x2 and 4x2 sizes; compact persistent notification |
| **Offline** | The last snapshot stays available without a network; stale data is marked honestly |
| **Data** | Open-Meteo `best_match`, CC BY 4.0, with visible attribution |
| **Privacy** | No ads, no analytics, no accounts, no background location |
| **Refresh** | Every 30 minutes in the background, pull to refresh, manual refresh from the widget |
| **Languages** | Russian and English |

## Current state

The app is functional: Open-Meteo data layer with an offline Room cache, weather home screen with current conditions, 48-hour hourly strip and chart, 5-day forecast and details, locations search by city or coordinates (latitude/longitude, N/S/E/W, DMS) with live parsing feedback and current location, English and Russian interface with in-app language switch, settings, 2x2 and 4x2 home screen widgets, compact persistent notification and 30-minute background refresh.
Build, lint, tests and formatting checks pass.

## Stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.5.0, Java 17 bytecode |
| Build | Gradle 9.9.4, AGP 9.5.3, version catalog, build-logic convention plugins |
| SDK | compileSdk 37.2, targetSdk 37, minSdk 29 (Android 10 baseline) |
| UI | Jetpack Compose (BOM 2026.12.00), Material 3, Navigation 3 |
| DI | Koin 4.2.2 |
| Data | Room (KSP 2.3.16), DataStore, Ktor Client, kotlinx.serialization |
| Background | WorkManager, Glance |
| Quality | Spotless + ktlint, Android Lint, JUnit 4 |

`minSdk` 29 is a deliberate modern baseline. The app code and libraries would also support API 26 (needed by `java.time` and notification channels), but Android 8–9 is not a support target; lowering it requires testing on API 26–28.

## Project layout

```text
app/                  application entry point, DI setup, navigation host
core/domain/          shared models, repository interfaces, freshness logic
core/data/            Open-Meteo client, repositories, Room, DataStore
core/designsystem/    design tokens, theme, icons, base components
core/ui/              formatters and shared state components
feature/weather/      current weather, hourly and daily forecast screens
feature/locations/    location list, search and permission flow
feature/settings/     units, theme, refresh and notification settings
feature/surfaces/     widget, notification and WorkManager workers
build-logic/          Gradle convention plugins
```

## Build, install and run

Requirements: JDK 17 or newer, Android SDK with platform 37.2 and build-tools 37.0.0, and a phone on Android 10+ for install and run.

Build the debug APK and run checks:

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Install on a connected phone with USB debugging enabled:

```bash
./gradlew installDebug
```

Or install the built APK directly:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Launch the app from the command line:

```bash
adb shell am start -n dev.sapphiron.weather/.MainActivity
```

Without a cable, copy the APK to the phone, open it in the file manager and allow installation from that source.
If `adb` is not in `PATH`, use `$ANDROID_HOME/platform-tools/adb`.

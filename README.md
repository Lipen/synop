# Synop

[![CI](https://github.com/Lipen/synop/actions/workflows/ci.yml/badge.svg)](https://github.com/Lipen/synop/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/Lipen/synop?sort=semver)](https://github.com/Lipen/synop/releases)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](#stack)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#stack)

**Fast, offline-first Android weather.**

Current conditions, an interactive hourly chart, a five-day forecast that unfolds in place, and a full day-by-day breakdown. No ads, no accounts, no noise.

**English** · [Русский](README.ru.md)

<p align="center">
  <img src="docs/assets/weather.png" width="30%" alt="Current weather and hourly chart">
  <img src="docs/assets/days.png" width="30%" alt="Day details and hourly charts">
  <img src="docs/assets/places.png" width="30%" alt="Saved places and location search">
</p>

## What it does

| | |
|---|---|
| **Now** | Temperature, feels-like, daily range, condition, precipitation chance and amount. |
| **Hourly chart** | Six hours of history and five days ahead, 1 / 2 / 3-day viewports, a smooth temperature curve with precipitation bars, exact values at the selected point, day bands and midnight separators. |
| **Five days** | Tap a day to expand its range (`up to 4°` / `from 2°`), precipitation and wind details in place. |
| **Days** | Summary cards, a weather plan (longest dry window, warmest hour), interactive temperature, precipitation and pressure charts, and an hourly list whose rows open on tap. |
| **Places** | City search, coordinate input (decimals, DMS, N/S/E/W, Cyrillic), saved places with coordinates, and device location as an explicit snapshot that resolves to a real place name. |
| **Surfaces** | 2×2 and 4×2 home screen widgets, a quiet ongoing notification with compact and expanded cards, and WorkManager refresh every 30 minutes. |
| **Offline-first** | One Room snapshot drives the app, widgets and notification; cached data stays available and is marked stale honestly. |
| **Preferences** | English and Russian, system / light / dark theme, units, refresh interval, persistent notification. |
| **Data** | Open-Meteo `best_match` (CC BY 4.0) and Open-Meteo / OpenStreetMap geocoding. |

## Stack

| | |
|---|---|
| Language | Kotlin, Java 17 bytecode |
| SDK | compileSdk 37.2, targetSdk 37, minSdk 29 |
| UI | Jetpack Compose, Material 3, Navigation 3 |
| Architecture | Koin, Room, DataStore, Ktor Client, kotlinx.serialization |
| Background | WorkManager, Glance |
| Build & quality | Gradle 9.9, AGP 9.5, version catalog, Spotless + ktlint, Android Lint, JUnit 4 |

## Build

Requires JDK 17+, Android SDK platform 37.2, build-tools 37.0.0.

```bash
just build      # debug APK
just check      # Spotless, unit tests, Android Lint
just install    # build and install on a connected device
```

Or plain Gradle:

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

```bash
./gradlew installDebug
# or
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.sapphiron.weather/.MainActivity
```

## Releases

- `VERSION` holds the release version; `just bump` raises it and moves the changelog entries under the new version.
- A manually dispatched Release workflow on `master` runs the checks, builds the APK, creates the `v0.x.y` tag and publishes the GitHub Release with the APK and its SHA-256 checksum.
- Signing and release steps are documented in [docs/RELEASE.md](docs/RELEASE.md).

## Project layout

```text
.
├── app/                  entry point, DI, navigation, tab bar
├── core/
│   ├── domain/           models, repository contracts, freshness rules
│   ├── data/             Open-Meteo client, Room, DataStore, refresh orchestrator
│   ├── designsystem/     theme, colors, shapes, tab icons
│   └── ui/               formatters, weather icons, shared UI helpers
├── feature/
│   ├── weather/          current weather, charts, forecast, Days tab
│   ├── locations/        saved places, search, coordinates, permissions
│   ├── settings/         units, theme, language, refresh, notifications
│   └── surfaces/         widgets, ongoing notification, WorkManager
├── build-logic/          Gradle convention plugins
├── docs/                 release guide and screenshots
├── .github/workflows/    CI and manually dispatched releases
├── VERSION               current release version
└── Justfile              developer commands
```

## License

Synop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. See [LICENSE](LICENSE) for the full text.

Weather data and place names keep their own terms: Open-Meteo (CC BY 4.0), © OpenStreetMap contributors (ODbL).

## Data and privacy

Weather data comes from Open-Meteo (CC BY 4.0). Place search uses Open-Meteo geocoding; reverse geocoding uses OpenStreetMap Nominatim, © OpenStreetMap contributors.

There are no ads, analytics, accounts or tracking SDKs. Coarse location is requested only when you choose to detect it, is never collected in the background, and stays on the device.

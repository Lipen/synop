# Synop

[![CI](https://github.com/Lipen/synop/actions/workflows/ci.yml/badge.svg)](https://github.com/Lipen/synop/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/Lipen/synop?sort=semver)](https://github.com/Lipen/synop/releases)
[![License: GPL-3.0](https://img.shields.io/github/license/Lipen/synop)](LICENSE)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](#stack)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#stack)

Offline-first weather app for Android.
Current conditions, hourly chart and five-day forecast, plus widgets and an ongoing notification.
No ads, accounts or analytics.

**English** · [Русский](README.ru.md)

<p align="center">
  <img src="docs/assets/weather.png" width="30%" alt="Current weather and hourly chart">
  <img src="docs/assets/days.png" width="30%" alt="Day details and hourly charts">
  <img src="docs/assets/places.png" width="30%" alt="Saved places and location search">
</p>

## Features

- Current weather, hourly chart for a 1, 2 or 3-day window, five-day forecast, 15-day forecast and 30-day seasonal outlook with charts and a day-by-day breakdown with an hourly list.
- Saved places: city search, coordinate input and device location on demand.
- 2×2 and 4×2 home screen widgets, an ongoing notification and background refresh every 30 minutes.
- Offline-first: the last forecast lives in Room and stays readable without network, with stale data marked.
- English and Russian, light and dark theme, units, refresh interval and notification toggle.

## Stack

| | |
|---|---|
| Language | [Kotlin](https://kotlinlang.org), [Java 17](https://openjdk.org/projects/jdk/17/) bytecode |
| SDK | [Android SDK](https://developer.android.com/studio/releases/platforms): compileSdk 37.2, targetSdk 37, minSdk 29 |
| UI | [Jetpack Compose](https://developer.android.com/compose), [Material 3](https://m3.material.io), [Navigation 3](https://developer.android.com/guide/navigation/navigation-3) |
| Architecture | [Koin](https://insert-koin.io), [Room](https://developer.android.com/training/data-storage/room), [DataStore](https://developer.android.com/topic/libraries/architecture/datastore), [Ktor Client](https://ktor.io/docs/client.html), [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) |
| Background | [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager), [Glance](https://developer.android.com/develop/ui/compose/glance) |
| Build & quality | [Gradle](https://gradle.org), [AGP](https://developer.android.com/build/releases/gradle-plugin), [version catalog](https://docs.gradle.org/current/userguide/version_catalogs.html), [Spotless](https://github.com/diffplug/spotless), [ktlint](https://github.com/pinterest/ktlint), [Android Lint](https://developer.android.com/studio/write/lint), [JUnit 4](https://junit.org/junit4/) |

## Build

Requires JDK 17+, Android SDK platform 37.2 and build-tools 37.0.0.

```bash
just build      # debug APK
just check      # Spotless, unit tests, Android Lint
just install    # build and install on a connected device
```

Or with Gradle directly:

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
./gradlew installDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Releases

- `VERSION` holds the current version; `just bump` raises it and moves the changelog entries under the new version.
- A manually dispatched Release workflow on `master` runs the checks, builds the APK, creates the `vX.Y.Z` tag and publishes the GitHub Release with the APK and its SHA-256 checksum.
- Signing and release steps are in [docs/RELEASE.md](docs/RELEASE.md).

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
├── scripts/              bump and release helpers
├── VERSION               current release version
└── Justfile              developer commands
```

## License

Synop is free software under the GNU General Public License, version 3 or (at your option) any later version. See [LICENSE](LICENSE) for the full text.

Weather data and place names keep their own terms: Open-Meteo (CC BY 4.0), © OpenStreetMap contributors (ODbL).

## Data and privacy

Weather data comes from Open-Meteo (CC BY 4.0); the 16–30 day outlook uses the Open-Meteo Seasonal API (ensemble mean). Place search uses Open-Meteo geocoding; reverse geocoding uses OpenStreetMap Nominatim, © OpenStreetMap contributors.

There are no ads, analytics, accounts or tracking SDKs. Coarse location is requested only when you choose to detect it, is never collected in the background and stays on the device.

# Synop

**Fast, offline-first Android weather.**

Current conditions, an interactive hourly chart, a five-day forecast that unfolds in place, and a full day-by-day breakdown. No ads, no accounts, no noise.

<p align="center">
  <img src="docs/assets/weather.png" width="30%" alt="Current weather and hourly chart">
  <img src="docs/assets/days.png" width="30%" alt="Day details and hourly charts">
  <img src="docs/assets/places.png" width="30%" alt="Saved places and location search">
</p>

## Features

- **Current weather** — temperature, feels-like, condition, daily range, precipitation chance and amount.
- **Hourly chart** — six hours of history and five days ahead, with 1 / 2 / 3-day viewports, a smooth temperature curve, precipitation bars, exact point values and day boundaries.
- **Five-day forecast** — tap any day to expand temperature range, precipitation and wind details in place.
- **Days** — summary cards, a day plan with the longest dry window and warmest hour, interactive temperature / precipitation / pressure charts, and an hour-by-hour list synced with the charts.
- **Places** — city search, coordinate input (decimal, DMS, N/S/E/W, Cyrillic), saved places, and device location as an explicit snapshot.
- **Surfaces** — 2×2 and 4×2 home screen widgets, a quiet ongoing notification, and WorkManager refresh every 30 minutes.
- **Offline-first** — one Room snapshot drives the app, widget and notification; cached data stays available and is marked stale when needed.
- **Preferences** — English and Russian, system / light / dark theme, units, refresh interval.
- **Data** — Open-Meteo `best_match` (CC BY 4.0) and Open-Meteo / OpenStreetMap geocoding.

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
app/                  entry point, DI, navigation, tab bar
core/domain/          models, repository contracts, freshness rules
core/data/            Open-Meteo client, Room, DataStore, refresh orchestrator
core/designsystem/    theme, colors, shapes, tab icons
core/ui/              formatters, weather icons, shared UI helpers
feature/weather/      current weather, charts, forecast, Days tab
feature/locations/    saved places, search, coordinates, permissions
feature/settings/     units, theme, language, refresh, notifications
feature/surfaces/     widget, ongoing notification, WorkManager
build-logic/          Gradle convention plugins
.github/workflows/    CI and manually dispatched releases
```

## License

Synop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. See [LICENSE](LICENSE) for the full text.

Weather data and place names keep their own terms: Open-Meteo (CC BY 4.0), © OpenStreetMap contributors (ODbL).

## Data and privacy

Weather data comes from Open-Meteo (CC BY 4.0). Place search uses Open-Meteo geocoding; reverse geocoding uses OpenStreetMap Nominatim, © OpenStreetMap contributors.

There are no ads, analytics, accounts or tracking SDKs. Coarse location is requested only when you choose to detect it, is never collected in the background, and stays on the device.

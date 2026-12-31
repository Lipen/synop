# Weather

Personal Android weather app for Saint Petersburg and Russia.
No ads, no tracking, no accounts.

The repository is at the scaffold stage: the Gradle build, module structure, Compose shell and base theme are in place.
Weather data and product features are being implemented next.

## Planned features

- Current conditions: temperature, feels-like, wind and gusts, humidity and dew point, pressure, cloud cover, precipitation.
- Hourly forecast for 48 hours with temperature and precipitation chart.
- 5-day forecast on the home screen.
- Details: wind and direction, pressure, humidity and dew point, cloud cover, precipitation and probability.
- Home screen widget in 2x2 and 4x2 sizes.
- Compact persistent notification with an open action.
- Multiple locations, manual city search and offline cache.
- Russian and English.

## Data

Forecast data comes from [Open-Meteo](https://open-meteo.com/) under CC BY 4.0.
The headline series is Open-Meteo `best_match`.
ECMWF IFS, DWD ICON-EU, MET Norway and ICON Global models are used to show model spread.

## Stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.5.0, Java 17 bytecode |
| Build | Gradle 9.9.4, AGP 9.5.3, version catalog, build-logic convention plugins |
| SDK | compileSdk 37.2, targetSdk 37, minSdk 29 |
| UI | Jetpack Compose (BOM 2026.12.00), Material 3, Navigation 3 |
| DI | Koin 4.2.2 |
| Data | Room (KSP 2.3.16), DataStore, Ktor Client, kotlinx.serialization |
| Background | WorkManager, Glance |
| Quality | Spotless + ktlint, Android Lint, JUnit 4 |

## Project layout

```text
app/                  application entry point, DI setup, navigation host
core/domain/          pure Kotlin domain models, repository interfaces, spread logic
core/data/            Open-Meteo client, repositories, Room, DataStore
core/designsystem/    design tokens, theme, icons, base components
core/ui/              formatters and shared state components
feature/weather/      current weather, hourly and daily forecast screens
feature/locations/    location list, search and permission flow
feature/settings/     units, theme, refresh and notification settings
feature/surfaces/     widget, notification and WorkManager workers
build-logic/          Gradle convention plugins
```

## Build

Requirements: JDK 17 or newer, Android SDK with platform 37.2 and build-tools 37.0.0.

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

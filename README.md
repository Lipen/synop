# Synop

> A quiet, offline-first weather station for Saint Petersburg.
> Glance at the answer, unfold the details. No ads, no accounts, no noise.

Synop (Russian: **Синоп**) is a personal Android weather app built around one rule: the first screen answers in a second, and anything deeper stays one tap away on the same screen.

<p>
  <img src="docs/assets/weather.png" width="260" alt="Synop weather screen">
  &nbsp;&nbsp;
  <img src="docs/assets/days.png" width="260" alt="Synop days screen">
</p>

## What it is

- **Weather now**: temperature, feels-like, condition, daily range, precipitation probability and amount.
- **Hourly chart**: 6 hours of history and 5 days of hourly data, a 1/2/3-day viewport, smooth temperature curve, precipitation bars, precise selected-point label and selected-time chip on the axis.
- **5-day forecast**: each day expands in place into explicit temperature range, precipitation and wind/gust details; nothing jumps to another screen.
- **Days tab**: pick any of the five days and see six compact summary cards, a **Day plan** (the longest dry window and the warmest hour), three interactive charts (temperature, precipitation, pressure) and a compact hour-by-hour list synced with the charts.
- **Locations**: city search, coordinate input (decimal, DMS, N/S/E/W, Cyrillic), device location as an honest snapshot, and fixed saved places with visible coordinates and mode icons.
- **Surfaces**: home screen widget in 2x2 and 4x2 sizes, compact persistent notification, and 30-minute WorkManager refresh with pull-to-refresh and an inline refresh progress button.
- **Offline-first**: one Room snapshot drives the app, widget and notification; the last data stays available without network and is marked stale honestly.
- **Languages**: Russian and English, system/light/dark theme, unit settings, refresh interval.
- **Data**: Open-Meteo `best_match` (CC BY 4.0, visible attribution); geocoding via Open-Meteo and OpenStreetMap Nominatim. No scraping, no unofficial endpoints.

## Product idea

Synop is not a map viewer, an AI chatbot or a widget factory. It is a personal weather station with progressive disclosure:

1. **Answer first** — the top of the screen is readable in one second.
2. **Depth on demand** — days, hours, stats and charts expand in place; no tutorial popups and no explaining obvious things.
3. **Honest numbers** — exact values, real precipitation bars instead of invented curves, visible update time and stale state.
4. **Quiet privacy** — no ads, analytics, accounts, tracking SDKs, background location or force-tracking. Device location is refreshed only on an explicit action.

Current version is pre-1.0 (`0.5.0-dev`). Releases are side-loaded from GitHub Releases. See the [release process](docs/RELEASE.md).

## Stack

| Area | Choice |
|---|---|
| Language | Kotlin, Java 17 bytecode |
| Build | Gradle 9.9, AGP 9.5, version catalog, build-logic convention plugins |
| SDK | compileSdk 37.2, targetSdk 37, minSdk 29 (Android 10 baseline) |
| UI | Jetpack Compose, Material 3, Navigation 3 |
| DI | Koin |
| Data | Room, DataStore, Ktor Client, kotlinx.serialization |
| Background | WorkManager, Glance |
| Quality | Spotless + ktlint, Android Lint (`warningsAsErrors`), JUnit 4 |

## Project layout

```text
app/                  application entry point, DI, navigation, tab icons
core/domain/          pure Kotlin models, repository contracts, freshness rules
core/data/            Open-Meteo client, repositories, Room, DataStore, refresh orchestrator
core/designsystem/    Synop palette, shapes, theme
core/ui/              formatters, shared weather icons
feature/weather/      current weather, hourly chart, 5-day forecast, Days tab
feature/locations/    saved places, search, coordinates, permission flow
feature/settings/     units, theme, language, refresh, notification
feature/surfaces/     Glance widget, persistent notification, WorkManager
build-logic/          Gradle convention plugins
.github/workflows/    CI and tagged releases
docs/                 release process and screenshots
```

## Build, install and run

Requirements: JDK 17 or newer, Android SDK platform 37.2 and build-tools 37.0.0, and an Android 10+ phone for install.

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

Install on a connected phone:

```bash
./gradlew installDebug
# or
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.sapphiron.weather/.MainActivity
```

The package id stays `dev.sapphiron.weather` across the Synop rename so existing installs keep receiving updates.

## Versioning and releases

- Tags are pre-1.0: `v0.<minor>.<patch>` optionally with a suffix (`v0.5.0`, `v0.6.0-rc1`).
- Local default version is `0.5.0-dev`; CI derives `versionName` from the tag and `versionCode` from the workflow run number.
- Release signing uses repository secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`); without them a test APK is signed with the debug key. See [docs/RELEASE.md](docs/RELEASE.md).
- GitHub Actions: `CI` runs formatting, tests, lint and builds the debug APK on pushes/PRs; `Release` publishes the APK and `.sha256` to GitHub Releases on `v0.*` tags.

## Notes

- `minSdk` 29 is a deliberate Android 10 baseline. Lowering to 26 would require testing on API 26–28.
- Open-Meteo attribution is visible in the app.
- All tracked docs and code are English, except `README.ru.md` and Russian string resources.

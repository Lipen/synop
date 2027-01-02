# Synop

[![CI](https://github.com/Lipen/synop/actions/workflows/ci.yml/badge.svg)](https://github.com/Lipen/synop/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/Lipen/synop?sort=semver)](https://github.com/Lipen/synop/releases)
[![License: GPL-3.0](https://img.shields.io/github/license/Lipen/synop)](LICENSE)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](#stack)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#stack)

**Weather without the noise: no ads, no account, no analytics, and the last forecast stays readable offline.**

Synop is a personal Android weather app for Saint Petersburg and the rest of Russia.
It packs current conditions, an interactive hourly chart, a 7/15/30-day forecast, a pager of day pages, an adaptive home screen widget and a quiet ongoing notification.
The stack is Kotlin, Jetpack Compose and Material 3 on the front, Room and Open-Meteo underneath.

**English** · [Русский](README.ru.md)

<p align="center">
  <img src="docs/assets/weather.png" width="30%" alt="Current weather and hourly chart in Synop">
  <img src="docs/assets/forecast.png" width="30%" alt="30-day temperature and precipitation charts">
  <img src="docs/assets/day.png" width="30%" alt="Day page with metric tiles and day plan">
</p>

## What it does

- **The main screen answers "what is it like right now".** A hero card with temperature, condition, feels-like and daily range sits above an interactive hourly chart.
- **The hourly chart is a timeline, not a picture.** It keeps six hours of history on the left and lets you drag through the next five days in a 24-hour viewport.
  Tap or drag to select an hour and get a value bubble at the point; precipitation gets its own bars and a separate label above the selected bar.
  `-1 h` and `+1 h` step through hours, and a quiet `Now` button appears only when you have moved away from the current hour.
- **Days are pages you can swipe.** Tapping a forecast row opens a day page built as a horizontal pager across the 15 days; swipe, or tap a day chip above.
  The page scroll resets on page change, so you always arrive at the top instead of the middle of yesterday's hourly list.
  Inside are eight metric tiles (temperature range, feels-like, pressure, precipitation, wind and gusts, humidity, cloud cover, UV index), a day plan with the driest window and warmest hour, temperature/precipitation/pressure charts and an expandable hourly list.
- **Forecast switches between 7, 15 and 30 days.** The first 15 days come from the Open-Meteo daily forecast. Days 16 to 30 come from the Open-Meteo Seasonal API and are drawn in grey: that is an ensemble mean trend, and the note above the charts says so.
- **One widget, many shapes.** The transparent Glance widget adapts to its real size: 5×1 is a single row with a clock and weather, 5×2 adds four-day columns with condition icons and separate high/low values, 5×3 grows precipitation under each day, and 5×4 adds a six-hour strip and a wind/humidity line.
  The clock opens system alarms, the weather opens the app, a day opens its page, an hour opens the hourly chart at that hour, and refresh shows a native spinner while forcing a network refresh.
  Each widget has its own place and toggles for feels-like and precipitation.
- **A notification that stays out of the way.** An ongoing low-importance notification with the current temperature drawn as its small icon, a compact line of key values, an expanded view with bold labels, and a tap that returns to Weather.
- **Places live behind the location name.** Search cities or coordinates (decimal commas, hemispheres, DMS, Cyrillic directions), save places, and ask for coarse device location only when you tap the button.
  Device location resolves to a readable place name and its card is never deleted; saved place names stay as you added them when you switch the app language.
- **Offline first and cheap on requests.** The last snapshot lives in Room, screens render it immediately and mark stale data instead of showing an endless spinner.
  Concurrent refreshes for one place collapse into a single request, and the background interval is 30 minutes, 1 hour or 3 hours.
- **Updates without Google Play.** The app checks GitHub Releases once a day in the background (and on demand), posts a notification when a new version is available, verifies the APK checksum, asks for the unknown-sources permission once and hands the file to the system installer.
  Debug builds use a separate `dev.sapphiron.weather.debug` id, can coexist with the release app and never check for updates.

## What it does not

- 16 to 30 days are a seasonal trend, not a precise forecast.
- There is no radar, minute-by-minute nowcast, map or social feed.
- There are no ads, tracking SDKs, accounts or backend of its own.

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

You need JDK 17+, Android SDK platform 37.2 and build-tools 37.0.0.

```bash
just build      # debug APK
just check      # Spotless, unit tests, Android Lint
just install    # build and install on a connected device
```

Or directly with Gradle:

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
./gradlew installDebug
```

The debug APK lands in `app/build/outputs/apk/debug/app-debug.apk`.
With `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` exported, local debug builds are signed with the release key too.

## Releases

- `VERSION` holds the current version.
- `just bump patch` (or `minor`, or `major`) updates `VERSION`, moves the `[Unreleased]` changelog entries under the new version and creates a signed `chore: release vX.Y.Z` commit.
- `just release` pushes `master` and dispatches the Release workflow, which runs the checks, builds a signed APK, creates the `vX.Y.Z` tag and publishes the GitHub Release with the APK and its SHA-256 checksum.
- Signing details and the manual fallback live in [docs/RELEASE.md](docs/RELEASE.md).

## Project layout

```text
.
├── app/                  entry point, DI, navigation, bottom tabs
├── core/
│   ├── domain/           models, repository contracts, freshness rules
│   ├── data/             Open-Meteo client, Room, DataStore, refresh orchestrator
│   ├── designsystem/     theme, colors, shapes, icons, page header
│   └── ui/               formatters, weather icons, shared UI helpers
├── feature/
│   ├── weather/          current weather, hourly chart, forecast, day pager
│   ├── locations/        saved places, search, coordinates, permissions
│   ├── settings/         units, theme, language, refresh, updates, notifications
│   └── surfaces/         widget, ongoing notification, WorkManager
├── build-logic/          Gradle convention plugins
├── docs/                 release guide and screenshots
├── .github/workflows/    CI and manually dispatched releases
├── scripts/              bump and release helpers
├── VERSION               current release version
└── Justfile              developer commands
```

## Data and privacy

Weather data comes from Open-Meteo (CC BY 4.0); the 16-30 day outlook uses the Open-Meteo Seasonal API (ensemble mean).
Place search uses Open-Meteo geocoding; reverse geocoding uses OpenStreetMap Nominatim, © OpenStreetMap contributors.
There are no ads, analytics, accounts or tracking SDKs.
Coarse location is requested only when you choose to detect it, is never collected in the background and stays on the device.
The app talks to GitHub API to check for releases, and only in release builds.

## License

Synop is free software under the GNU General Public License, version 3 or (at your option) any later version.
See [LICENSE](LICENSE) for the full text.

# Agent Guide

## Project

Offline-first Android weather app for Android 10+.
No ads, no analytics, no accounts.
Licensed under GPL-3.0-or-later (`LICENSE`, root commit).
All tracked content is in English, except `README.ru.md` and Russian string resources.

## Repository layout

| Path | Responsibility |
|---|---|
| `app/` | Application class, main activity, navigation host, DI entry point, notification channels |
| `core/domain/` | Pure Kotlin domain models, repository interfaces, model spread and freshness rules |
| `core/data/` | Open-Meteo client, repositories, Room, DataStore, refresh orchestrator |
| `core/designsystem/` | Tokens, theme, icons, base Compose components without domain knowledge |
| `core/ui/` | Domain-to-text formatters and shared UI state components |
| `feature/weather/` | Current weather, hourly and daily forecast, details, charts |
| `feature/locations/` | Locations, search, location permission flow |
| `feature/settings/` | Units, theme, refresh, widget and notification settings |
| `feature/surfaces/` | Glance widget, persistent notification, WorkManager workers |
| `build-logic/` | Gradle convention plugins |

Dependency direction: features depend on `core:domain`, `core:ui` and `core:designsystem`; never on `core:data`.
`core:domain` is a pure Kotlin JVM module with no Android dependencies.
`core:designsystem` does not reference domain types.
`app` wires feature and data modules together.

## Build and checks

Use the Gradle wrapper. Do not use a system Gradle installation.

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
./gradlew installDebug                 # install debug APK on a connected device
./gradlew connectedDebugAndroidTest   # when a device is attached
```

Run the installed app:

```bash
adb shell am start -n dev.sapphiron.weather/.MainActivity
```

Or install the built APK directly: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
Use `$ANDROID_HOME/platform-tools/adb` when `adb` is not in `PATH`.

Requirements: JDK 17 or newer, Android SDK platform 37.2, build-tools 37.0.0.

## Toolchain constraints

- SDK: `compileSdk` 37.2, `targetSdk` 37, `minSdk` 29 (Android 10).
  `minSdk` 29 is a deliberate modern baseline, not a hard library floor: the libraries support API 23–24 and `java.time`/notification channels need 26.
  Raising it further only drops devices and saves a few compatibility branches.
  Lowering it to 26 requires API 26–28 device/emulator testing and updates to this file and both READMEs.
- Kotlin 2.5.0 is the current stable version pinned in `gradle/libs.versions.toml`.
- AGP 9.5.3 uses built-in Kotlin: never apply `org.jetbrains.kotlin.android`.
  Apply `org.jetbrains.kotlin.plugin.compose` in Compose modules and `org.jetbrains.kotlin.plugin.serialization` in data modules.
- Dependency injection uses Koin 4.2.2: declare bindings in Koin `module { }` blocks, resolve ViewModels with `koinViewModel()` and obtain dependencies in workers and Glance through Koin.
- Annotation processing uses KSP2 only, currently for Room. Do not add kapt.
- Lint runs with `warningsAsErrors = true`.
  `GradleDependency` and `NewerVersionAvailable` are disabled because versions are managed manually in the catalog.

## Architecture rules

- Offline-first: UI and surfaces read from Room; network only updates the cache.
- Unidirectional data flow: `ViewModel` exposes `StateFlow<UiState>`, UI sends events.
- Single source of truth: Room for weather and locations, DataStore for settings.
- Shared data models live in `core:domain` and are used by network parsing, Room and UI.
  They may carry `@Serializable` and Room annotations; do not create duplicate DTO, entity and UI copies.
  Data access is only through repository interfaces from `core:domain`.
  Features must not use DAOs, Ktor or the database directly.
- Room uses `fallbackToDestructiveMigration`: schema changes recreate the database, no migrations are written.
- All domain timestamps are `Instant`.
  The daily forecast calendar field (`date`) is local to the location timezone.
- Internal units are metric SI: °C, m/s, hPa, mm, degrees.
  Unit conversion happens only in formatters.
- Weather provider is hidden behind `WeatherProvider`.
  Raw Open-Meteo parsing stays internal to `core:data`.
- Headline forecast series is Open-Meteo `best_match` (default when `models` is omitted).
  Explicit models (`icon_eu`, `ecmwf_ifs`, `metno_seamless`, `icon_global`) are reserved for the deferred model spread feature in P1.
  Do not replace the headline with naive averaging.
- Refresh goes through a single-flight `RefreshOrchestrator`; parallel refreshes for one location must collapse into one network request.
- Forecast data comes from free, open sources with attribution: Open-Meteo Forecast API (CC BY 4.0) for current/hourly/15-day daily data, and Open-Meteo Seasonal API (ensemble mean) for the 16-30 day seasonal outlook. Other free, open data sources may be added with visible attribution.
- Never scrape pages or use unofficial/closed endpoints such as Yandex or Gismeteo; avoid services that need paid API keys.

## UI rules

- Compose and Material 3 for all screens; Navigation 3 for navigation.
- XML resources only for widget metadata, app icon, launch theme and notification resources.
- Glance uses `RemoteViews` under the hood; that is the only widget path.
- Kotlin-first. Java is allowed for interop but do not add Java-only code without a concrete reason.
- Strings live in resources: English in `values/`, Russian in `values-ru/`.
- TalkBack descriptions, 48dp touch targets and font scaling up to 200% are required.
- No custom chart library; charts are drawn on Compose `Canvas`.

## Background and surfaces

- Periodic refresh uses one unique WorkManager request, default every 30 minutes.
- No foreground service, no exact alarms and no background location.
- Persistent notification is a regular ongoing notification on a low-importance channel.
- Request `ACCESS_COARSE_LOCATION` only on explicit user action; never request background location.
- The persistent notification is disabled by default.
  Request `POST_NOTIFICATIONS` only when the user turns it on in settings, not at startup.
- Releases are published by the manually dispatched Release workflow on `master`; local builds go via adb or file transfer.

## Versioning and releases

- Use SemVer: `0.1.0`, `0.2.0`, ... up to `1.0.0`.
- `VERSION` at the repository root is the single source of truth.
- `just bump [patch|minor|major]` (default `minor`) raises `VERSION`, moves `[Unreleased]` changelog entries under the new version and commits `chore: release vX.Y.Z`; `major` is refused while the project is `0.x`.
- Choose the bump by the change: `patch` for fixes and small polish, `minor` (default) for features and noticeable UI changes.
- Local builds use `<VERSION>-dev` as `versionName` and `versionCode` 1000.
- Release builds are dispatched from `master`; CI uses `versionName` from `VERSION` and `versionCode = 1000 + GITHUB_RUN_NUMBER`, creates the `vX.Y.Z` tag and publishes the GitHub Release.
- Release builds use R8 and resource shrinking, signed from repository secrets when present.

## Changelog

- Maintain `CHANGELOG.md` following [Keep a Changelog 2.0](https://keepachangelog.com/en/2.0.0/).
- Record user-visible changes under `## [Unreleased]` in the section that fits: `Added`, `Changed`, `Deprecated`, `Removed`, `Fixed`, `Security`.
- Add the changelog entry in the same commit as the change it describes.
- Do not list internal refactors, build chores, docs typos or test-only changes unless users notice them.
- On release, move the `[Unreleased]` entries under `## [x.y.z] - YYYY-MM-DD`, then open a fresh empty `[Unreleased]` section.
- Releases stay in the `0.x` line until `1.0.0` is explicitly planned.
- Add comparison links at the bottom only when a public repository URL exists.

## Code conventions

- Spotless with ktlint (`ktlint_official` style, max line length 120); run `./gradlew spotlessApply` before committing.
- Public API comments only when they explain non-obvious behavior.
  Comments explain why, not what.
- No dead code, unused dependencies or placeholder implementations.
  Every added helper, flag or abstraction must justify its existence.
- Prefer fakes in tests; use MockK only at Android SDK boundaries.
- Store real API response samples in `src/test/resources/fixtures` for parser tests.
- No API keys or secrets in tracked files; Open-Meteo requires no key.

## Git

- Default branch: `master`.
- Conventional commits with a lowercase imperative subject only, no body.
- Commits are signed; never commit unsigned or bypass signing.
- Commit after each finished, verified step.
- Do not push unless explicitly asked.

# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/2.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Release builds check GitHub Releases once a day in the background and post a notification when a new version is available; tapping it opens the in-app update banner. The update settings show the schedule and can request notification permission.
- Detail tiles on the main screen now open modal bottom sheets with a visualization and a small interaction for each metric: wind compass with a 12-hour strip, pressure barometer and trend chart, side-by-side air/feels-like thermometers with dual-line chart, humidity drop with dew-point comfort zone, interactive cloud sky scene with sun/moon arc, skyline and daily cloud ribbon, 12-hour precipitation bars with summary, UV gauge with hourly chart and protection range, and a draggable sun arc with countdown.

### Fixed

- Wind direction labels keep the familiar `южный` / `south` wording, the compass has cardinal markers, and the wind arrow starts near the source edge, passes through the centre and points toward the opposite side (south wind points upward); the cloud scene keeps its star field and cloud shapes stable while scrubbing through hours.

## [0.3.0] - 2027-01-02

### Added

- Debug builds use the `dev.sapphiron.weather.debug` application id and the `Synop (debug)` / `Синоп (debug)` launcher label, so they coexist with the release build; in-app update checks are disabled in debug builds.
- Widget refresh shows a native indeterminate spinner while updating; the manual refresh button forces a network refresh and no longer hangs offline.
- Widget day columns show dates (`Mon` / `4 Jan`) on 5×3 and taller layouts.

### Fixed

- Widget clock text never wraps or gets clipped: its font is measured against the available width and shrunk if needed, and the clock block takes only the width it needs.
- The 5×2 widget forecast shows left-aligned day columns with a condition icon and separate high/low temperatures (`+4° +2°`) in larger adaptive typography; wide weather details scale with the widget size.
- Wide widget top row splits into a left clock block (large `SAT, 2 Jan` date under the time) and a right-aligned weather block: icon with temperature, condition/feels line, place line, and the refresh button spanning the last two lines.
- Wide widgets 5×3 and taller show precipitation probability and amount under each forecast day; 5×4 and taller add a six-hour forecast strip (13:00–18:00 with icons and temperatures, tapping opens that hour), a wind/humidity line above the place, and adaptive spacing between the clock/weather, hourly and daily blocks. Short widgets keep no precipitation or extra lines.
- Notification taps return to the Weather tab; the ongoing notification is restored on app start only when enabled.
- In-app APK downloads no longer abort after 10 seconds; widget refresh is compatible with Android 10–11 and the empty-forecast edge no longer crashes.
- Weather probability details use the current hour, and UTC-hour truncation no longer breaks locations with 30/45-minute offsets; forecast day lists follow the selected range.
- Location search reports resolving state until the place is saved; Android 10 gets a current-location request and last-known fallback works with providers disabled.
- Settings preserve a downloaded update across navigation; freshness updates with time, dates roll over at midnight, and hourly list keys tolerate repeated DST hours.
- Touch targets reach 48dp for hourly rows and location buttons, and the notification switch is labelled for TalkBack.

## [0.2.0] - 2027-01-02

### Added

- Home screen widget with a big live clock and weather right-aligned next to it: temperatures are signed (`+3°`, `+1…+4 °C`), tapping the clock opens the system alarms, the weather opens the app, a day opens that day page, and the refresh button refreshes the widget's place. Per-widget configuration picks the place and toggles feels-like and precipitation. The transparent layout adapts to the real size: a one-line row, a compact 2×2 card, or a wide card with 3–4 forecast days; typography, day count, precipitation line and extra wind/humidity line appear or disappear by size.
- In-app updates from GitHub Releases: the app checks the latest release once a day on launch and on demand in Settings → About, downloads the APK with SHA-256 verification and opens the system installer after allowing installs from unknown sources.

### Changed

- `versionCode` is derived from `VERSION`: a local `-dev` build sorts just above the release of the same version and the next version sorts above both, so a locally built APK signed with the release key installs over the matching release; with release keystore variables present, local debug builds use that signing.

## [0.1.0] - 2027-01-02

### Added

- Current weather with feels-like temperature, daily range, wind and gusts, pressure, humidity, dew point, cloud cover and precipitation.
- Interactive hourly chart with six hours of history and horizontal scrolling across five days in a fixed 24-hour window; tap or drag to pick an hour, with a precise value label at the point, a selected-time chip on the axis, day bands and dashed midnight separators.
- Five-day forecast list on the main screen, with each row opening the day page.
- Day page with a day picker, summary grid, `Weather plan` (longest dry window and warmest hour), temperature, precipitation and pressure charts, and an hourly list whose details open on tap.
- `Places` screen with city and coordinate search (decimal comma, hemispheres, DMS, Cyrillic directions), saved places with coordinates, and a permanent device-location card that resolves to a concrete place name and is never deleted.
- Offline Room cache shared by the app, 2×2 and 4×2 home screen widgets and the persistent notification, with honest staleness markers.
- Persistent notification with a compact card (condition icon, signed temperature, feels-like, wind, precipitation) and an expanded card with labelled feels-like, wind and direction, gusts, pressure, humidity and precipitation.
- Settings for temperature, wind, pressure and precipitation units, theme, app language (system, English, Russian), background refresh interval, persistent notification and data sources.
- English and Russian localisation with localised number, date and unit formatting, TalkBack descriptions for charts and controls, and layouts that hold up to 200% font scale.
- Release tooling: `VERSION` as the single source of truth, `just bump` to move the version and changelog, GitHub Actions CI on `master`, and a manually dispatched Release workflow that tags `v0.x.y` and publishes the APK with a SHA-256 checksum to GitHub Releases.

### Changed

- Bottom navigation has two tabs, `Weather` and `Forecast`; `Places` opens from the place name in the header as a nested page with a back button.
- Background refresh setting offers 30 minutes (default and recommended), 1 hour and 3 hours with a short explanation; values below 30 minutes read as 30.
- The `About` card in settings links to the GitHub repository.
- Interface rebuilt around a fast answer first and details on demand: expanded days and hours open in place instead of new screens, charts replace duplicated hourly strips, and nothing explains the obvious.
- Places screen rebuilt: `My location` is a permanent card separate from saved places, the active place is always visible, and removing the active saved place falls back to the device or the next place.
- Launcher icon shows a white cloud with a copper sun on an indigo gradient; the palette is indigo and copper with atmospheric gradients.
- Notification details are unlabelled where units speak for themselves.
- Weather header shows live relative freshness next to the update time (`Updated at 18:36 (3s ago)`) and the refresh action is a quiet unboxed icon while pull-to-refresh stays available.
- Charts have a `Now` / `Сейчас` reset: it sits in the hourly chart controls row and replaces the `Now` legend in today's day chart headers; tapping returns the selection to the current hour without shifting the layout.
- Day charts start at the first available hour instead of leaving the earlier part of the day blank; the x-axis labels follow the visible range.
- The ongoing notification uses the temperature number as its small icon (visible in the status bar) and bolds the condition and parameter labels in the expanded view.
- Days charts for today extend into the next morning so the visible range is at least 12 hours ahead of now, with a dashed midnight divider and the now line kept inside the range.
- UV index: current value and level in the details grid, daily maximum and level in the 5-day forecast and in the Days metric grid.
- Details grid pairs UV index with a Sun tile (sunrise, sunset, daylight duration) to keep two columns even.
- Forecast page with a 15-day outlook: daily temperature range and precipitation charts with a Week / 15 days toggle, and a day list that opens any forecast day on the day page; the day page works for all 15 days.
- Chart and label cleanup: day labels use short `Today` / `Tomorrow` / weekday forms in bands, selectors and lists, the five-day list opens a day page instead of expanding inline, and `-0°` rounding artifacts are gone.
- Forecast lists show the daily low at the same text size as the high, so sub-zero pairs like `-20° / -30°` read equally well.
- 15-day forecast rows stay compact (day, date, condition, precipitation, high/low) and open the detailed day page on tap.
- Forecast page adds a `30 days` range: days 16-30 come from the free Open-Meteo Seasonal API (ensemble mean), shown as temperature-range and precipitation charts plus a seasonal-trend list; days 1-15 stay on the standard daily forecast.
- Day details are one horizontally swipeable page per forecast day: swiping left/right moves to the previous/next day, the day selector stays in sync, and switching days resets the scroll to the top.
- Zero precipitation is drawn as a thin baseline line on hourly, day and forecast bar charts instead of an empty gap.
- Precipitation charts share a dedicated blue color, and in the 30-day outlook the seasonal trend (days 16-30) is drawn grey in charts and the list with a caption.
- Day page composes lazily and prefetches neighbouring days, and hourly rows render as lazy list items, so swiping between days and scrolling the hourly list stay smooth.
- Main-to-details flow cleaned up: the five-day section links to `All days` and the forecast page opens on 15 days, the 1/2/3-day window switch is gone (fixed 24-hour window), hero chips use whole degrees, the hourly header labels precipitation, the day page opens with a `Day forecast` header, and duplicate min–max captions are dropped.
- Data attributions (Open-Meteo CC BY 4.0, © OpenStreetMap contributors) live in Settings → Data sources.
- Hourly chart shows the selected point's temperature in a label above the marker and precipitation as a pill above its bar; the selected-hour header uses whole degrees instead of tenths.

### Fixed

- Refresh progress lives inside the refresh icon and is held for at least 900 ms, so fast refreshes no longer cut the spinner and the header does not shift.
- Selected hour is anchored to a timestamp, so background refreshes do not move the selection to a neighbouring hour.
- Device location lookup times out after four seconds with a last-known fallback, and a permanently denied permission opens the app settings instead of failing silently.
- Deleting the active saved place always leaves an active place; the remaining place is chosen once in the repository.
- Daily range, chart axes and units avoid `max`/`min` jargon and decimal clutter (`5°`, `86%…91%`, `6.4 m/s`).
- The chart's history segment shows `Yesterday` / `Вчера` instead of the weekday name.

### Security

- No ads, trackers or accounts; coarse location is requested only on explicit user action and never in the background.
- Open-Meteo (CC BY 4.0) and © OpenStreetMap contributors (Nominatim) are credited in the app and public documentation.

# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/2.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Android project scaffold with nine modules, a Gradle version catalog and build-logic convention plugins.
- Compose shell with a Material 3 base theme and Koin dependency injection.
- Project documentation in English and Russian, plus an agent guide.
- Weather home screen with current conditions, 48-hour hourly strip and chart, 5-day forecast, and wind, pressure, humidity, cloud cover and precipitation details.
- Open-Meteo data layer with offline Room cache and 30-minute background refresh.
- Locations screen with city and coordinate search (including negative values, N/S/E/W, DMS and Cyrillic directions), live parse preview and error hints, current location and primary location selection.
- Settings for units, theme, language (System, English, Русский), refresh interval, notification and data sources.
- Localized widgets, notifications, number and date formatting, and app-language geocoding requests.
- Home screen widgets in 2x2 and 4x2 sizes with manual refresh.
- Compact persistent notification with an open action.
- Redesigned weather screen with atmospheric hero, selectable hourly cards, interactive 48-hour temperature and precipitation chart, labeled axes, and equal-height detail cards with full wind directions.
- Redesigned settings and locations screens with grouped cards, segmented selectors, language system-language sublabels, and clearer controls.
- Non-breaking spaces in units and labels, plus clearer precipitation and cloud details.
- Shimmer loading skeleton for the weather screen, animated hero temperature and condition updates, refresh progress line and animated chart selection.
- Six past hours on the hourly chart, 1/2/3-day overview with animated morphing and horizontal scrolling across the full forecast, plus −1 h/+1 h selection buttons.
- Monotone cubic smoothing for the temperature curve, integer nice axis labels, and Today/Tomorrow/weekday labels on the chart axis.
- Expandable daily forecast rows with animated details, explicit temperature range, precipitation probability and amount, and wind/gust details.
- Dashed vertical midnight separators on the hourly chart.
- Day bands above the hourly chart and compact hour labels without `:00` or repeated day names.
- Cross-screen navigation improvements: location title opens Locations, Back from a secondary tab returns to Weather, Back collapses an expanded day, and per-tab state is preserved.
- Clear-search action, duplicate-place reuse when adding search results, and a Retry action on the weather error banner.
- Active-location card and location-mode icons that clearly distinguish device location from a fixed saved place, with a refresh label matching the current mode.
- Layout-stable refresh progress and selected-hour readout, animated error/stale banners, and documented rationale for the Android 10 `minSdk` 29 baseline.
- Compact circular refresh button whose icon crossfades into an inline progress spinner, held for at least 900 ms so fast refreshes do not cut the animation; pull-to-refresh remains available and keeps its indicator only for the pull gesture.
- Full weekday names in the day bands above the hourly chart.
- Removed unlabeled colored temperature-range bars from the 5-day forecast; daily rows and expanded details use explicit min/max values instead.
- Integer nice-number temperature axis on the hourly chart and a precise micro-label beside the selected point.
- Removed the redundant 24-hour strip: the interactive chart is now the single hourly forecast, with selected condition/temperature readout and a highlighted selected-time chip on its bottom axis.
- Removed obvious on-screen instructional hints from the hourly chart and 5-day forecast headers.
- Removed the unnecessary chart title and replaced boxy `24/48/72 h` buttons with a full-width segmented `1/2/3 days` control; the selected hour readout now serves as the chart header.
- Added the `Days` tab: five-day picker, daily summary cards with pressure/humidity/wind ranges and averages, hourly temperature and pressure charts, and an hour-by-hour detail list.
- Daily forecast rows now label temperatures explicitly as `макс` and `мин` instead of an unlabeled slash.
- Locations now show exact coordinates in search results, saved places, and the active card for both device location and fixed places; removed explanatory mode hints.
- Device location lookup now times out after 4 seconds with a last-known fallback and shows a `Locating…` state in the button instead of hanging silently.
- Hourly chart now has a precipitation scale on the right, units in the legend, and selected-point labels with both exact temperature and precipitation amount.
- Day charts are interactive with a compact value label near the selected point, a selected-time chip on the bottom axis, and a current-time line for today (temperature and pressure curves, precipitation bars); the hourly list is now compact with only the selected hour expanding, synced with all charts; percentage ranges use `86%…91%`.
- Axis rows now hide labels that would collide with the selected-time chip instead of drawing text over text.
- Day plan card on «Дни»: longest dry window with its peak precipitation chance and the warmest hour with feels-like temperature.
- Selected hour on the main and days charts is anchored to its timestamp, so background refreshes no longer shift the selected hour to a neighbour.
- Unit tests for nearest-hour resolution, precipitation, temperature and linear nice-axis scaling, day aggregation, and day plan calculation.
- Selecting a search result now dismisses the keyboard; permanent location permission denial shows an «Open settings» action and the location button opens app settings instead of relaunching a blocked permission request.
- TalkBack descriptions for hourly and day charts include the selected time and values; header location names ellipsize at 200% font scale and bottom navigation labels stay on one line.
- Hero temperature chip no longer shows a duplicated range like `4…4 °C` when rounded daily min and max match.
- Renamed the product to Synop / «Синоп» with a custom sun launcher icon, linear tab icons, a unified indigo/copper palette and atmospheric background gradients.
- Pre-1.0 versioning (`0.5.0-dev` locally, `v0.x.y` tags), optional release signing via environment secrets, GitHub Actions CI with debug APK artifact and a tagged GitHub Release workflow publishing the APK and checksum.
- Public `docs/RELEASE.md` release process and screenshots in the README.
- New indigo/copper palette and blue atmospheric gradients replace the teal scheme; launcher background and widget colors follow the same palette.
- Clean custom bottom tab bar with equal segments, animated capsule indicator, one-line labels, and a set of filled Material tab icons implemented as `ImageVector`.
- Rebuilt Places screen: `My location` is a permanent, non-deletable card separate from saved places; active mode is shown by radio indicator and `In use`; saved places use compact rows with delete icons; removing the active saved place falls back to device location or the next saved place, removing the device slot or the last place is ignored, and the invariant is enforced once in `LocationsRepositoryImpl` with repository tests; search field with leading icon and inline results card.
- Persistent notification no longer shows `Updated at …`; it uses a custom `RemoteViews` card with a condition icon and large temperature on the left and a compact `Feels like` / `Wind` / `Precipitation` list on the right, while the small icon still follows the condition (sun, moon, cloud, rain, snow, thunderstorm).
- Removed the cramped geocoding footer from the Places screen; weather, geocoding and reverse-geocoding attributions now live together in Settings → Data sources, and the About text no longer calls the app personal.
- Launcher icon redrawn as a centered sun glyph inside the adaptive safe zone.
- Notification card now uses a larger transparent-background condition icon, a bigger temperature with a `+` sign for non-negative values, and theme-aware icon tinting.
- Saved place rows show their coordinates under the city and country.
- Device location now resolves to a concrete place name (for example `Санкт-Петербург`) instead of showing a generic `My location` label: the Places card and the weather header show the resolved name with a `Detected on this device` caption and exact coordinates, and the name is kept or re-resolved on each coordinate refresh.
- Persistent notification card drops the `Wind` and `Precipitation` labels and shows `6.4 m/s` and `0.2 mm · 100%` directly, so the lines are no longer ellipsized; only the feels-like temperature keeps its `Feels like` wording.
- Hourly list on `Days` no longer keeps the selected hour expanded: rows stay collapsed until tapped, each row has a rotating chevron, tapping a row toggles its details and selects the hour, and selecting an hour on a chart collapses the open row.
- Persistent notification now has a real expanded view: collapsed card keeps the compact `Feels like` / wind / precipitation lines, while the expanded card shows a smaller condition icon, temperature, condition and labelled details for feels-like, wind with direction, gusts, pressure, humidity and precipitation.
- Daily forecast rows label the day range as `до 4°` / `от 2°` (`up to 4°` / `from 2°`) instead of `макс`/`мин`.
- Hourly list rows on `Days` no longer show a chevron: tapping a row expands or collapses its details, only one row stays expanded, and the expanded state resets when the tab is opened again or the day changes.

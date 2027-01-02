# Синоп

[![CI](https://github.com/Lipen/synop/actions/workflows/ci.yml/badge.svg)](https://github.com/Lipen/synop/actions/workflows/ci.yml)
[![Последний релиз](https://img.shields.io/github/v/release/Lipen/synop?sort=semver)](https://github.com/Lipen/synop/releases)
[![Лицензия: GPL-3.0](https://img.shields.io/github/license/Lipen/synop)](LICENSE)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](#стек)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#стек)

**Погода без шума: без рекламы, аккаунта и аналитики, а последний прогноз читается даже без сети.**

«Синоп» это личная погода для Android, сделанная для Петербурга и остальной России.
Текущая погода, интерактивный график по часам, прогноз на 7, 15 и 30 дней, страницы дней с горизонтальным свайпом, адаптивный виджет на рабочий стол и тихое постоянное уведомление.
Внутри Kotlin, Jetpack Compose и Material 3, в основе данных Room и Open-Meteo.

[English](README.md) · **Русский**

<p align="center">
  <img src="docs/assets/weather-ru.png" width="30%" alt="Текущая погода и график по часам в Синопе">
  <img src="docs/assets/forecast-ru.png" width="30%" alt="Графики температуры и осадков на 30 дней">
  <img src="docs/assets/day-ru.png" width="30%" alt="Страница дня с плитками и погодным планом">
</p>

## Что умеет

- **Главный экран отвечает на вопрос «что там сейчас».** Герой-карточка с температурой, состоянием, ощущаемой температурой и диапазоном дня, под ней интерактивный график по часам.
- **График по часам это таймлайн, а не картинка.** Слева шесть часов истории, дальше можно тянуть окно на 24 часа через следующие пять дней.
  Тап или перетаскивание выбирает час и показывает пузырь со значением у точки; у осадков свои столбцы и отдельная подпись над выбранным столбцом.
  Кнопки `-1 ч` и `+1 ч` шагают по часам, а тихая кнопка `Сейчас` появляется только когда вы ушли с текущего часа.
- **Дни листаются как страницы.** Тап по строке прогноза открывает страницу дня, собранную как горизонтальный пейджер на 15 дней: свайп или чип дня сверху.
  Скролл страницы сбрасывается при переключении, поэтому вы всегда попадаете наверх, а не в середину вчерашнего списка часов.
  Внутри восемь плиток (диапазон температур, ощущается, давление, осадки, ветер и порывы, влажность, облачность, УФ-индекс), погодный план с самым сухим окном и самым тёплым часом, три графика и раскрывающийся список по часам.
- **Прогноз переключается между 7, 15 и 30 днями.** Первые 15 дней приходят из дневного прогноза Open-Meteo. Дни с 16 по 30 берутся из Open-Meteo Seasonal API и рисуются серым: это средние по ансамблю, и подпись над графиками говорит об этом прямо.
- **Один виджет, много форм.** Прозрачный виджет на Glance подстраивается под реальный размер: 5×1 это строка с часами и погодой, 5×2 добавляет четыре дня с иконками и отдельными максимумом и минимумом, 5×3 добавляет осадки под днями, а 5×4 ещё и полосу на шесть часов и строку ветра с влажностью.
  Часы открывают будильники системы, погода открывает приложение, день открывает свою страницу, час открывает график на этом часе, а кнопка обновления крутит нативный спиннер и честно ходит в сеть.
  У каждого виджета своё место и переключатели ощущаемой температуры и осадков.
- **Уведомление не мешает.** Постоянное уведомление на канале низкой важности: текущая температура рисуется как маленькая иконка, в компактной строке ключевые значения, в развёрнутой подписи жирным, а тап возвращает на «Погоду».
- **Места живут за названием города.** Поиск по городам и координатам (десятичная запятая, полушария, DMS, кириллические направления), сохранённые места и геолокация по кнопке.
  Местоположение устройства превращается в читаемое название места, его карточка никогда не удаляется, а названия сохранённых мест не переводятся при смене языка приложения.
- **Офлайн и экономные запросы.** Последний снимок лежит в Room, экраны сразу рисуют кэш и помечают устаревшие данные вместо бесконечного спиннера.
  Параллельные обновления одного места схлопываются в один запрос, а фоновый интервал можно выбрать: 30 минут, 1 час или 3 часа.
- **Обновления без Google Play.** Приложение раз в сутки в фоне и по кнопке проверяет релизы на GitHub, присылает уведомление о новой версии, проверяет SHA-256 APK, один раз просит разрешение на установку из неизвестных источников и отдаёт файл системному установщику.
  Debug-сборки живут под отдельным `dev.sapphiron.weather.debug`, стоят рядом с релизной и вообще не проверяют обновления.

## Чего не умеет

- 16-30 дней это сезонный тренд, а не точный прогноз.
- Здесь нет радара, поминутного nowcast, карт и социальной ленты.
- Нет рекламы, трекеров, аккаунтов и собственного бэкенда.

## Стек

| | |
|---|---|
| Язык | [Kotlin](https://kotlinlang.org), байткод [Java 17](https://openjdk.org/projects/jdk/17/) |
| SDK | [Android SDK](https://developer.android.com/studio/releases/platforms): compileSdk 37.2, targetSdk 37, minSdk 29 |
| UI | [Jetpack Compose](https://developer.android.com/compose), [Material 3](https://m3.material.io), [Navigation 3](https://developer.android.com/guide/navigation/navigation-3) |
| Архитектура | [Koin](https://insert-koin.io), [Room](https://developer.android.com/training/data-storage/room), [DataStore](https://developer.android.com/topic/libraries/architecture/datastore), [Ktor Client](https://ktor.io/docs/client.html), [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) |
| Фон | [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager), [Glance](https://developer.android.com/develop/ui/compose/glance) |
| Сборка и качество | [Gradle](https://gradle.org), [AGP](https://developer.android.com/build/releases/gradle-plugin), [version catalog](https://docs.gradle.org/current/userguide/version_catalogs.html), [Spotless](https://github.com/diffplug/spotless), [ktlint](https://github.com/pinterest/ktlint), [Android Lint](https://developer.android.com/studio/write/lint), [JUnit 4](https://junit.org/junit4/) |

## Сборка

Нужны JDK 17+, Android SDK platform 37.2 и build-tools 37.0.0.

```bash
just build      # debug APK
just check      # Spotless, unit-тесты, Android Lint
just install    # сборка и установка на подключённое устройство
```

Или напрямую через Gradle:

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
./gradlew installDebug
```

Debug APK окажется в `app/build/outputs/apk/debug/app-debug.apk`.
Если экспортированы `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` и `RELEASE_KEY_PASSWORD`, локальные debug-сборки тоже подписываются релизным ключом.

## Релизы

- `VERSION` хранит текущую версию.
- `just bump patch` (или `minor`, или `major`) обновляет `VERSION`, переносит записи из `[Unreleased]` под новую версию и создаёт подписанный коммит `chore: release vX.Y.Z`.
- `just release` пушит `master` и запускает Release workflow: проверки, подписанный APK, тег `vX.Y.Z` и GitHub Release с APK и контрольной суммой SHA-256.
- Подпись и ручной запасной путь описаны в [docs/RELEASE.md](docs/RELEASE.md).

## Структура

```text
.
├── app/                  точка входа, DI, навигация, нижние вкладки
├── core/
│   ├── domain/           модели, контракты репозиториев, свежесть данных
│   ├── data/             клиент Open-Meteo, Room, DataStore, оркестратор обновления
│   ├── designsystem/     тема, цвета, формы, иконки, заголовок страницы
│   └── ui/               форматтеры, иконки погоды, общие UI-хелперы
├── feature/
│   ├── weather/          текущая погода, график по часам, прогноз, пейджер дней
│   ├── locations/        места, поиск, координаты, разрешения
│   ├── settings/         единицы, тема, язык, обновления, уведомления
│   └── surfaces/         виджет, постоянное уведомление, WorkManager
├── build-logic/          Gradle convention-плагины
├── docs/                 инструкция по релизам и скриншоты
├── .github/workflows/    CI и релизы, запускаемые вручную
├── scripts/              скрипты bump и release
├── VERSION               текущая версия
└── Justfile              команды разработчика
```

## Данные и приватность

Погода приходит из Open-Meteo (CC BY 4.0), обзор на 16-30 дней из Open-Meteo Seasonal API (средние по ансамблю).
Поиск мест использует геокодирование Open-Meteo, обратное геокодирование: OpenStreetMap Nominatim, © OpenStreetMap contributors.
В приложении нет рекламы, аналитики, аккаунтов и трекеров.
Грубая геолокация запрашивается только по нажатию, не собирается в фоне и остаётся на устройстве.
К GitHub API приложение обращается только для проверки обновлений и только в релизных сборках.

## Лицензия

Synop распространяется по GNU General Public License версии 3 или (по вашему выбору) любой более поздней версии.
Полный текст в [LICENSE](LICENSE).

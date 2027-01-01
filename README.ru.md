# Синоп

[![CI](https://github.com/Lipen/synop/actions/workflows/ci.yml/badge.svg)](https://github.com/Lipen/synop/actions/workflows/ci.yml)
[![Последний релиз](https://img.shields.io/github/v/release/Lipen/synop?sort=semver)](https://github.com/Lipen/synop/releases)
[![Лицензия: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](#стек)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#стек)

**Быстрая офлайн-погода для Android.**

Текущая погода, интерактивный график по часам, прогноз на пять дней, который раскрывается на месте, и подробный разбор по дням. Без рекламы, аккаунтов и лишнего шума.

[English](README.md) · **Русский**

<p align="center">
  <img src="docs/assets/weather-ru.png" width="30%" alt="Текущая погода и график по часам">
  <img src="docs/assets/days-ru.png" width="30%" alt="Подробности дня и графики">
  <img src="docs/assets/places-ru.png" width="30%" alt="Сохранённые места и поиск">
</p>

## Что умеет

| | |
|---|---|
| **Сейчас** | Температура, ощущается, диапазон дня, условие, вероятность и количество осадков. |
| **График по часам** | Шесть часов истории и пять дней вперёд, обзоры на 1 / 2 / 3 дня, плавная кривая температуры со столбцами осадков, точные значения у выбранной точки, полосы дней и пунктир полночи. |
| **Пять дней** | Нажмите на день — прямо в списке раскроются диапазон (`до 4°` / `от 2°`), осадки и ветер с порывами. |
| **Дни** | Сводные карточки, погодный план (самое длинное сухое окно и самый тёплый час), интерактивные графики температуры, осадков и давления и почасовой список, строки которого раскрываются по нажатию. |
| **Места** | Поиск городов, ввод координат (десятичные, DMS, N/S/E/W, кириллица), сохранённые места с координатами и местоположение устройства как явный снимок, который разрешается в реальное название места. |
| **Поверхности** | Виджеты 2×2 и 4×2, тихое постоянное уведомление со свёрнутой и развёрнутой карточкой и фоновое обновление раз в 30 минут. |
| **Офлайн по умолчанию** | Приложение, виджеты и уведомление читают один снимок из Room; кэш остаётся доступен без сети и честно помечается устаревшим. |
| **Настройки** | Русский и английский, системная / светлая / тёмная тема, единицы измерения, интервал обновления, постоянное уведомление. |
| **Данные** | Open-Meteo `best_match` (CC BY 4.0), геокодирование Open-Meteo и OpenStreetMap. |

## Стек

| | |
|---|---|
| Язык | Kotlin, байткод Java 17 |
| SDK | compileSdk 37.2, targetSdk 37, minSdk 29 |
| UI | Jetpack Compose, Material 3, Navigation 3 |
| Архитектура | Koin, Room, DataStore, Ktor Client, kotlinx.serialization |
| Фон | WorkManager, Glance |
| Сборка и качество | Gradle 9.9, AGP 9.5, version catalog, Spotless + ktlint, Android Lint, JUnit 4 |

## Сборка

Нужны JDK 17+, Android SDK platform 37.2 и build-tools 37.0.0.

```bash
just build      # debug APK
just check      # Spotless, unit-тесты, Android Lint
just install    # сборка и установка на подключённое устройство
```

Или обычным Gradle:

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

```bash
./gradlew installDebug
# или
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.sapphiron.weather/.MainActivity
```

## Релизы

- `VERSION` хранит версию релиза; `just bump` поднимает её и переносит записи ченжлога под новую версию.
- Release-workflow запускается вручную на `master`: проверки, сборка APK, тег `v0.x.y` и GitHub Release с APK и контрольной суммой SHA-256.
- Подпись и порядок выпуска описаны в [docs/RELEASE.md](docs/RELEASE.md).

## Структура

```text
.
├── app/                  точка входа, DI, навигация, нижняя панель
├── core/
│   ├── domain/           модели, контракты репозиториев, свежесть данных
│   ├── data/             Open-Meteo, Room, DataStore, оркестратор обновления
│   ├── designsystem/     тема, цвета, формы, иконки вкладок
│   └── ui/               форматтеры, иконки погоды, общие UI-хелперы
├── feature/
│   ├── weather/          погода, графики, прогноз, экран «Дни»
│   ├── locations/        места, поиск, координаты, разрешения
│   ├── settings/         единицы, тема, язык, обновление, уведомления
│   └── surfaces/         виджеты, постоянное уведомление, WorkManager
├── build-logic/          Gradle convention-плагины
├── docs/                 инструкция по релизам и скриншоты
├── .github/workflows/    CI и релизы, запускаемые вручную
├── VERSION               текущая версия
└── Justfile              команды разработчика
```

## Лицензия

Synop — свободное ПО: распространяется по GNU General Public License версии 3 или (по вашему выбору) любой более поздней версии. Полный текст — в [LICENSE](LICENSE).

Данные погоды и названия мест живут по своим правилам: Open-Meteo (CC BY 4.0), © OpenStreetMap contributors (ODbL).

## Данные и приватность

Погода приходит из Open-Meteo (CC BY 4.0). Поиск мест использует геокодирование Open-Meteo, обратное геокодирование — OpenStreetMap Nominatim, © OpenStreetMap contributors.

В приложении нет рекламы, аналитики, аккаунтов и трекеров. Грубая геолокация запрашивается только по вашему действию, не собирается в фоне и остаётся на устройстве.

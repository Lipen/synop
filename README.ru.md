# Синоп

[![CI](https://github.com/Lipen/synop/actions/workflows/ci.yml/badge.svg)](https://github.com/Lipen/synop/actions/workflows/ci.yml)
[![Последний релиз](https://img.shields.io/github/v/release/Lipen/synop?sort=semver)](https://github.com/Lipen/synop/releases)
[![Лицензия: GPL-3.0](https://img.shields.io/github/license/Lipen/synop)](LICENSE)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](#стек)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#стек)

Офлайн-погода для Android.
Текущая погода, график по часам и прогноз на пять дней, плюс виджеты и постоянное уведомление.
Без рекламы, аккаунтов и аналитики.

[English](README.md) · **Русский**

<p align="center">
  <img src="docs/assets/weather-ru.png" width="30%" alt="Текущая погода и график по часам">
  <img src="docs/assets/days-ru.png" width="30%" alt="Подробности дня и графики">
  <img src="docs/assets/places-ru.png" width="30%" alt="Сохранённые места и поиск">
</p>

## Возможности

- Текущая погода, график по часам на 1, 2 или 3 дня, прогноз на пять дней и разбор по дням с почасовым списком.
- Сохранённые места: поиск городов, ввод координат и местоположение устройства по запросу.
- Виджеты 2×2 и 4×2, постоянное уведомление и фоновое обновление раз в 30 минут.
- Офлайн-режим: последний прогноз хранится в Room и читается без сети, устаревшие данные помечаются.
- Русский и английский, светлая и тёмная тема, единицы измерения, интервал обновления и переключатель уведомления.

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
./gradlew installDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Релизы

- `VERSION` хранит текущую версию; `just bump` поднимает её и переносит записи ченжлога под новую версию.
- Release-workflow запускается вручную на `master`: проверки, сборка APK, тег `vX.Y.Z` и GitHub Release с APK и контрольной суммой SHA-256.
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

Synop распространяется по GNU General Public License версии 3 или (по вашему выбору) любой более поздней версии. Полный текст в [LICENSE](LICENSE).

Данные погоды и названия мест живут по своим правилам: Open-Meteo (CC BY 4.0), © OpenStreetMap contributors (ODbL).

## Данные и приватность

Погода приходит из Open-Meteo (CC BY 4.0). Поиск мест использует геокодирование Open-Meteo, обратное геокодирование: OpenStreetMap Nominatim, © OpenStreetMap contributors.

В приложении нет рекламы, аналитики, аккаунтов и трекеров. Грубая геолокация запрашивается только по вашему действию, не собирается в фоне и остаётся на устройстве.

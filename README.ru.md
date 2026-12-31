# Погода

Личное Android-приложение погоды для Санкт-Петербурга и России.
Без рекламы, трекинга и аккаунтов.

Репозиторий находится на стадии каркаса: готова сборка Gradle, структура модулей, Compose-оболочка и базовая тема.
Реализация данных и функций идёт следующей.

## Что планируется

- Текущая погода: температура, ощущается как, ветер и порывы, влажность и точка росы, давление, облачность, осадки.
- Почасовой прогноз на 48 часов с графиком температуры и осадков.
- Прогноз на 5 дней на главном экране.
- Детали: ветер и направление, давление, влажность и точка росы, облачность, осадки и вероятность.
- Виджет рабочего стола 2x2 и 4x2.
- Компактное постоянное уведомление с действием «Открыть».
- Несколько мест, поиск города и офлайн-кэш.
- Русский и английский языки.

## Данные

Прогноз приходит из [Open-Meteo](https://open-meteo.com/) по лицензии CC BY 4.0.
Заголовочный ряд — `best_match` от Open-Meteo.
Модели ECMWF IFS, DWD ICON-EU, MET Norway и ICON Global используются для показа расхождения моделей.

## Стек

| Область | Выбор |
|---|---|
| Язык | Kotlin 2.5.0, байткод Java 17 |
| Сборка | Gradle 9.9.4, AGP 9.5.3, version catalog, convention-плагины в build-logic |
| SDK | compileSdk 37.2, targetSdk 37, minSdk 29 |
| UI | Jetpack Compose (BOM 2026.12.00), Material 3, Navigation 3 |
| DI | Koin 4.2.2 |
| Данные | Room (KSP 2.3.16), DataStore, Ktor Client, kotlinx.serialization |
| Фон | WorkManager, Glance |
| Качество | Spotless + ktlint, Android Lint, JUnit 4 |

## Структура проекта

```text
app/                  точка входа, DI, навигация
core/domain/          чистый Kotlin: доменные модели, интерфейсы репозиториев, логика разброса
core/data/            клиент Open-Meteo, репозитории, Room, DataStore
core/designsystem/    токены, тема, иконки, базовые компоненты
core/ui/              форматтеры и общие компоненты состояний
feature/weather/      текущая погода, почасовой и дневной прогноз
feature/locations/    список мест, поиск, разрешения
feature/settings/     единицы, тема, обновление и уведомления
feature/surfaces/     виджет, уведомление и воркеры WorkManager
build-logic/          Gradle convention-плагины
```

## Сборка

Требования: JDK 17 или новее, Android SDK с платформой 37.2 и build-tools 37.0.0.

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
```

APK появится в `app/build/outputs/apk/debug/app-debug.apk`.

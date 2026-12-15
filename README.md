# MOEX Monitor

[![Android CI](https://github.com/dubininalexander/moex-monitor/actions/workflows/android-ci.yml/badge.svg?branch=main)](https://github.com/dubininalexander/moex-monitor/actions/workflows/android-ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

Android-приложение для наблюдения за акциями и облигациями Московской биржи. Список бумаг хранится локально, котировки загружаются через открытое MOEX ISS API, а на экране деталей доступны график свечей и опциональный AI-анализ через GigaChat.

Проект учебно-портфолио: он не является торговым терминалом и не даёт инвестиционных рекомендаций.

## Возможности

- Добавление акций и облигаций по ISIN.
- Список наблюдения с поиском, фильтрами, сортировкой, группировкой и двумя режимами отображения.
- Актуальные котировки MOEX ISS: цена, изменение за день, объём, данные по облигациям.
- «Умное» обновление списка с прогрессом и возможностью отмены.
- Локальное хранение бумаг и последних снимков цен в Room — список доступен без сети.
- Экран деталей с графиком свечей, изменением цены и метриками облигаций.
- AI-анализ бумаги через GigaChat в debug-сборке.

## Скриншоты

| Список наблюдения | Детали бумаги | Добавление ISIN |
| --- | --- | --- |
| <img src="docs/screenshots/01-watchlist.png" width="260" alt="Список наблюдения"> | <img src="docs/screenshots/02-security-details.png" width="260" alt="Детали бумаги с графиком"> | <img src="docs/screenshots/03-add-security.png" width="260" alt="Добавление ISIN"> |

## Стек

Kotlin, Jetpack Compose, Material 3, MVVM + UseCase, Hilt, Room, Retrofit/OkHttp, Kotlin Coroutines и Flow.

## Архитектура

Приложение разделено на слои:

- `ui` — Compose-экраны, `UiState`, `UiAction`, `UiEffect`, ViewModel;
- `domain` — модели, интерфейсы репозиториев и use case-сценарии;
- `data` — MOEX/GigaChat API, Room, data sources, мапперы и реализации репозиториев;
- `di` — граф зависимостей Hilt.

Подробнее: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). Справочник по MOEX ISS API: [docs/moex-iss-api-guide.md](docs/moex-iss-api-guide.md).

## Запуск

Требования:

- актуальная Android Studio;
- JDK 21;
- Android SDK 36.1.

Откройте проект в Android Studio и запустите конфигурацию `app` либо соберите из терминала:

```bash
./gradlew :app:assembleDebug
```

Минимальная версия Android — 13 (API 33), целевая — Android 16 (API 36).

### GigaChat

AI-анализ необязателен. Ключ не хранится в репозитории и передаётся только в debug-сборку.

Поддерживаются три источника конфигурации, в порядке приоритета:

1. Gradle property `gigachatAuthKey`;
2. переменная окружения `GIGACHAT_AUTH_KEY`;
3. запись `gigachatAuthKey=...` в `local.properties`.

Пример для `~/.gradle/gradle.properties`:

```properties
gigachatAuthKey=Basic <ваш_base64_ключ>
```

Release-сборка ключ не содержит, поэтому в ней AI-анализ недоступен без отдельной настройки.

## Тесты

Локальные тесты не требуют сети: API MOEX подменяется MockWebServer с сохранёнными ответами.

```bash
./gradlew :app:testDebugUnitTest
```

Live-тесты обращаются к реальному MOEX ISS API и запускаются отдельно:

```bash
./gradlew :app:liveTest
```

## CI

В GitHub Actions на каждый push и pull request в `main` выполняются сборка debug-APK и локальные unit-тесты. Live-тесты в CI не запускаются, так как обращаются к реальному API MOEX.

## Структура проекта

```text
app/src/main/java/com/moexmonitor/app/
├── data/       # API, Room, data sources, репозитории
├── domain/     # модели, use case, интерфейсы репозиториев
├── ui/         # Compose-экраны, навигация, тема
├── di/         # Hilt-модули
└── util/       # общие утилиты
```

## Ограничения

- Обновление котировок ручное: приложение не опрашивает биржу в фоне.
- AI-анализ — демонстрационная функция; ключ GigaChat не должен попадать в публичные сборки.
- Приложение не выполняет сделки и не заменяет брокерский терминал.

## Лицензия

Проект распространяется по лицензии MIT. Подробности — в [LICENSE](LICENSE).

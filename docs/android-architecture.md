# Архитектура проекта: MOEX Monitor

Документ описывает рекомендуемую архитектуру проекта `MOEX Monitor` на базе подхода `MVVM + Repository + UseCase` с учётом текущих требований приложения:
- получение данных из `MOEX ISS API`;
- локальное хранение через `Room`;
- фильтр и пользовательские настройки;
- автообновление данных;
- интеграция с `GigaChat`;
- постепенное развитие от MVP к более полной версии.

---

## 1. Зачем нужна эта архитектура

Для `MOEX Monitor` есть сразу несколько независимых зон ответственности:
- UI и экраны приложения;
- состояние экранов и пользовательские действия;
- бизнес-логика добавления/удаления бумаг;
- поиск бумаги по `ISIN`;
- получение рыночных данных из `MOEX ISS API`;
- локальный кэш через `Room`;
- хранение пользовательского фильтра;
- интеграция с `GigaChat`.

Если всё это складывать в `Activity` или `ViewModel`, код быстро станет трудно поддерживать. Поэтому приложение лучше разделить на слои:
- `ui` — отображение и взаимодействие с пользователем;
- `domain` — бизнес-логика и use cases;
- `data` — работа с API, БД и настройками;
- `di` — сборка зависимостей;
- `util` — общие вспомогательные вещи.

---

## 2. Базовый принцип

Архитектура строится вокруг следующего правила:

```text
UI не должен напрямую работать с Retrofit, Room или внешним API.
```

Поток данных должен быть таким:

```text
Composable / Screen
    -> ViewModel
        -> UseCase
            -> Repository
                -> RemoteDataSource / LocalDataSource / Preferences
```

---

## 3. Слои архитектуры

### 3.1 UI layer

Сюда входят:
- `Composable`-экраны;
- UI-компоненты;
- `ViewModel`;
- `UiState`;
- обработка пользовательских действий.

UI-слой должен:
- отображать состояние;
- отправлять пользовательские действия в `ViewModel`;
- не содержать сетевой логики;
- не работать с БД напрямую;
- не содержать бизнес-правила уровня приложения.

### 3.2 Domain layer

Сюда входят:
- доменные модели;
- `UseCase`;
- интерфейсы репозиториев;
- бизнес-правила приложения.

Примеры use cases:
- `AddSecurityByIsinUseCase`
- `RemoveSecurityUseCase`
- `RefreshSecurityUseCase`
- `RefreshAllSecuritiesUseCase`
- `GetSecurityDetailsUseCase`
- `RequestAiAnalysisUseCase`
- `ObserveFilterUseCase`
- `SetFilterUseCase`

Именно здесь удобно хранить правила:
- нельзя добавить бумагу дважды;
- максимум 50 бумаг;
- сначала поиск по `ISIN`, потом работа по `SECID`;
- AI-анализ должен запускаться вручную.

### 3.3 Data layer

Сюда входят:
- API-клиенты;
- DTO;
- `Room` entities и `DAO`;
- data sources;
- реализации репозиториев;
- мапперы между DTO / Entity / Domain.

Data-слой отвечает за техническую реализацию доступа к данным:
- как отправить запрос к `MOEX ISS API`;
- как сохранить данные в `Room`;
- как прочитать фильтр из `DataStore`;
- как получить ответ от `GigaChat`.

### 3.4 DI layer

Сюда входят:
- провайдеры зависимостей;
- модули `Hilt` или `Koin`;
- wiring для `Room`, `Retrofit`, `Repository`, `UseCase`.

### 3.5 Util layer

Сюда входят:
- форматтеры;
- константы;
- result wrappers;
- общие расширения;
- валидаторы.

---

## 4. Почему именно MVVM + Repository + UseCase

### Почему `MVVM`

`MVVM` хорошо подходит для `Android + Jetpack Compose`, потому что:
- `ViewModel` удобно переживает lifecycle;
- `Compose` хорошо работает с `StateFlow` / `UiState`;
- UI остаётся декларативным;
- логика состояния не утекает в `Activity`.

`ViewModel` должна:
- получать данные через use cases;
- преобразовывать их в `UiState`;
- обрабатывать пользовательские действия;
- управлять загрузкой, ошибками и пустыми состояниями.

### Почему `Repository`

`Repository` нужен как единая точка доступа к данным. Он скрывает от `ViewModel` и `UseCase` такие детали:
- из сети пришли данные или из БД;
- как именно работает `MOEX ISS API`;
- как выбирается `SECID/BOARDID`;
- как кэшируются котировки;
- где хранится фильтр пользователя.

### Почему `UseCase`

`UseCase` нужен, когда операция — это не просто один вызов метода, а отдельный бизнес-сценарий.

Примеры:
- добавить бумагу по `ISIN`;
- обновить все бумаги;
- получить детальную информацию;
- запросить AI-анализ;
- сохранить выбранный фильтр.

---

## 5. Рекомендуемая структура папок

Ниже — рекомендуемая структура внутри `app/src/main/java/com/moexmonitor/app/`.

```text
com/moexmonitor/app/
├── MainActivity.kt
├── MoexMonitorApp.kt
│
├── di/
│   ├── AppModule.kt
│   ├── DatabaseModule.kt
│   ├── NetworkModule.kt
│   ├── RepositoryModule.kt
│   └── UseCaseModule.kt
│
├── data/
│   ├── api/
│   │   ├── moex/
│   │   │   ├── MoexApi.kt
│   │   │   ├── dto/
│   │   │   └── mapper/
│   │   └── gigachat/
│   │       ├── GigaChatApi.kt
│   │       ├── dto/
│   │       └── mapper/
│   ├── db/
│   │   ├── AppDatabase.kt
│   │   ├── entity/
│   │   ├── dao/
│   │   └── mapper/
│   ├── datastore/
│   │   ├── UserPreferencesDataStore.kt
│   │   └── PreferencesKeys.kt
│   ├── datasource/
│   │   ├── remote/
│   │   └── local/
│   └── repository/
│       ├── SecuritiesRepositoryImpl.kt
│       ├── PricesRepositoryImpl.kt
│       ├── AiAnalysisRepositoryImpl.kt
│       └── UserPreferencesRepositoryImpl.kt
│
├── domain/
│   ├── model/
│   │   ├── Security.kt
│   │   ├── SecurityType.kt
│   │   ├── MarketType.kt
│   │   ├── PriceSnapshot.kt
│   │   ├── SecurityDetails.kt
│   │   ├── AiAnalysis.kt
│   │   ├── FilterType.kt
│   │   └── AppError.kt
│   ├── repository/
│   │   ├── SecuritiesRepository.kt
│   │   ├── PricesRepository.kt
│   │   ├── AiAnalysisRepository.kt
│   │   └── UserPreferencesRepository.kt
│   └── usecase/
│       ├── AddSecurityByIsinUseCase.kt
│       ├── RemoveSecurityUseCase.kt
│       ├── ObserveSavedSecuritiesUseCase.kt
│       ├── RefreshSecurityUseCase.kt
│       ├── RefreshAllSecuritiesUseCase.kt
│       ├── GetSecurityDetailsUseCase.kt
│       ├── RequestAiAnalysisUseCase.kt
│       ├── ObserveFilterUseCase.kt
│       └── SetFilterUseCase.kt
│
├── ui/
│   ├── navigation/
│   │   ├── AppNavGraph.kt
│   │   ├── Destinations.kt
│   │   └── NavArguments.kt
│   ├── screen/
│   │   ├── list/
│   │   ├── add/
│   │   ├── details/
│   │   └── analysis/
│   ├── component/
│   │   ├── SecurityCard.kt
│   │   ├── FilterChips.kt
│   │   ├── ErrorState.kt
│   │   ├── EmptyState.kt
│   │   └── LoadingState.kt
│   └── theme/
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
│
└── util/
    ├── result/
    │   ├── AppResult.kt
    │   └── ErrorMapper.kt
    ├── formatter/
    │   ├── PriceFormatter.kt
    │   ├── PercentFormatter.kt
    │   └── DateTimeFormatter.kt
    ├── validation/
    │   └── IsinValidator.kt
    └── dispatcher/
        └── AppDispatchers.kt
```

---

## 6. Что где должно лежать

### `ui/`

Здесь лежит:
- всё, что связано с отрисовкой;
- navigation;
- `Composable`;
- `ViewModel`;
- `UiState`.

Здесь не должно лежать:
- `Retrofit` вызовов;
- `Room DAO`;
- логики парсинга ответов `MOEX`;
- логики сохранения в БД.

### `domain/model/`

Здесь лежат чистые модели, с которыми удобно работать в приложении:
- `Security`
- `PriceSnapshot`
- `SecurityDetails`
- `AiAnalysis`

Это не DTO и не Entity.

### `domain/repository/`

Здесь лежат интерфейсы репозиториев:
- `SecuritiesRepository`
- `PricesRepository`
- `AiAnalysisRepository`
- `UserPreferencesRepository`

### `domain/usecase/`

Здесь лежит логика сценариев приложения.

Например `AddSecurityByIsinUseCase` должен:
- провалидировать `ISIN`;
- проверить лимит 50;
- проверить дубликат;
- выполнить поиск в `MOEX`;
- определить `SECID`, `BOARDID`, `market`;
- сохранить бумагу в локальную БД.

### `data/api/moex/`

Здесь лежит всё, что связано с `MOEX ISS API`:
- `Retrofit` interface;
- DTO;
- парсеры табличных ответов;
- мапперы API -> domain/data models.

### `data/api/gigachat/`

Здесь лежит:
- клиент `GigaChat`;
- DTO запроса и ответа;
- маппинг результата анализа.

### `data/db/`

Здесь лежит:
- `Room Database`;
- `Entity`;
- `DAO`;
- мапперы Entity -> Domain.

### `data/datasource/`

Здесь лежит прослойка над конкретными источниками данных.

Примеры:
- `MoexRemoteDataSource` — инкапсулирует сетевые вызовы в `MOEX`;
- `SecurityLocalDataSource` — инкапсулирует работу с `SecurityDao`;
- `PreferencesLocalDataSource` — работает с фильтром и настройками.

### `data/repository/`

Здесь лежат реализации domain-репозиториев. Их задача — связать remote data sources, local data sources, preferences и мапперы.

### `di/`

Здесь лежит вся сборка зависимостей проекта.

### `util/`

Здесь лежит то, что не относится строго к одному экрану или слою.

---

## 7. Минимальный набор папок для старта MVP

Если не хочется сразу создавать весь объём структуры, можно начать с упрощённой версии:

```text
com/moexmonitor/app/
├── MainActivity.kt
├── di/
├── data/
│   ├── api/
│   ├── db/
│   ├── repository/
│   └── datastore/
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
├── ui/
│   ├── navigation/
│   ├── screen/
│   └── component/
└── util/
```

То есть на старте можно не дробить всё слишком мелко, но логические границы слоёв лучше сохранить сразу.

---

## 8. Как связаны папки между собой

Допустимые зависимости:

```text
ui -> domain
ui -> util

domain -> (не должен зависеть от ui)

data -> domain

di -> data + domain
```

Нежелательно:
- `ui` напрямую зависит от `data/api`;
- `ui` напрямую зависит от `data/db`;
- `domain` зависит от `ui`;
- `domain` зависит от Android framework;
- `Composable` вызывает `Retrofit`.

---

## 9. Пример потока выполнения

### Добавление бумаги по `ISIN`

```text
AddSecurityScreen
    -> AddSecurityViewModel
        -> AddSecurityByIsinUseCase
            -> SecuritiesRepository
                -> MoexRemoteDataSource
                -> SecurityLocalDataSource
```

### Автообновление списка

```text
SecuritiesListScreen
    -> SecuritiesListViewModel
        -> RefreshAllSecuritiesUseCase
            -> SecuritiesRepository / PricesRepository
                -> MoexRemoteDataSource
                -> PriceLocalDataSource
```

### AI-анализ

```text
SecurityDetailsScreen
    -> SecurityDetailsViewModel
        -> RequestAiAnalysisUseCase
            -> AiAnalysisRepository
                -> GigaChatRemoteDataSource
                -> AiAnalysisLocalDataSource
```

---

## 10. Где должны лежать тесты

```text
app/src/test/java/com/moexmonitor/app/
├── data/
│   ├── api/
│   ├── mapper/
│   └── repository/
├── domain/
│   ├── usecase/
│   └── validation/
└── util/
```

Инструментальные UI-тесты:

```text
app/src/androidTest/java/com/moexmonitor/app/
└── ui/
    ├── list/
    ├── add/
    ├── details/
    └── analysis/
```

---

## 11. Практические правила, чтобы не переусложнить проект

### Хорошо
- держать `ViewModel` тонкой;
- выносить сценарии в `UseCase`;
- хранить маппинг отдельно;
- разделять `DTO`, `Entity`, `Domain Model`;
- использовать `Repository` как единую точку доступа к данным.

### Плохо
- вызывать `Retrofit` из `ViewModel`;
- использовать `Room Entity` прямо в UI;
- класть всю бизнес-логику в `Composable`;
- создавать слишком много абстракций без необходимости;
- делать use case для совсем тривиального геттера без пользы.

---

## 12. Практическая рекомендация именно для этого проекта

Для `MOEX Monitor` лучше использовать умеренно чистую структуру:
- `MVVM` для UI;
- `Repository` для доступа к данным;
- `UseCase` для значимых сценариев;
- `Room` как локальный источник истины для watchlist и snapshot'ов;
- `DataStore` для фильтра и мелких настроек;
- отдельные мапперы для `MOEX`, потому что API табличный;
- отдельный пакет для `GigaChat`, чтобы не смешивать две интеграции.

---

## 13. Что можно упростить на старте

На MVP можно не создавать всё из списка сразу. Можно начать с:
- одного `SecuritiesRepository`;
- одного `MoexRemoteDataSource`;
- одного `SecurityDao` и одного `PriceSnapshotDao`;
- экранов `list`, `add`, `details`;
- 3–5 ключевых use cases вместо полного набора.

---

## 14. Итог

Рекомендуемая архитектура для `MOEX Monitor`:

```text
MVVM + Repository + UseCase
```

потому что она:
- хорошо подходит для `Android + Compose`;
- отделяет UI от источников данных;
- упрощает тестирование;
- помогает работать с `MOEX ISS API`, `Room` и `GigaChat` без хаоса;
- позволяет начать с MVP и не ломать архитектуру при дальнейшем росте проекта.

Главная идея:

```text
UI показывает состояние.
ViewModel управляет экраном.
UseCase реализует сценарий.
Repository решает, откуда брать данные.
Data layer работает с API, БД и настройками.
```
# Архитектура проекта: MOEX Monitor

Документ описывает рекомендуемую архитектуру проекта `MOEX Monitor` на базе подхода `MVVM + Repository + UseCase` с учётом текущих требований приложения:
- получение данных из `MOEX ISS API`;
- локальное хранение через `Room`;
- фильтр и пользовательские настройки;
- автообновление данных;
- интеграция с `GigaChat`;
- постепенное развитие от MVP к более полной версии.

---

## 1. Зачем нужна эта архитектура

Для `MOEX Monitor` есть сразу несколько независимых зон ответственности:
- UI и экраны приложения;
- состояние экранов и пользовательские действия;
- бизнес-логика добавления/удаления бумаг;
- поиск бумаги по `ISIN`;
- получение рыночных данных из `MOEX ISS API`;
- локальный кэш через `Room`;
- хранение пользовательского фильтра;
- интеграция с `GigaChat`;
- тестирование бизнес-логики отдельно от Android UI.

Если всё это складывать в `Activity` или `ViewModel`, код быстро станет трудно поддерживать.

Поэтому для проекта рекомендуется разделить приложение на слои:
- `ui` — отображение и взаимодействие с пользователем;
- `domain` — бизнес-логика и use cases;
- `data` — работа с API, БД и настройками;
- `di` — сборка зависимостей;
- `util` — общие вспомогательные вещи.

---

## 2. Базовый принцип

Архитектура строится вокруг следующего правила:

```text
UI не должен напрямую работать с Retrofit, Room или внешним API.
```

Поток данных должен быть таким:

```text
Composable / Screen
    -> ViewModel
        -> UseCase
            -> Repository
                -> RemoteDataSource / LocalDataSource / Preferences
```

И обратно:

```text
RemoteDataSource / LocalDataSource
    -> Repository
        -> UseCase
            -> ViewModel
                -> UiState
                    -> Composable / Screen
```

---

## 3. Слои архитектуры

## 3.1 UI layer

### Что входит
- `Composable`-экраны;
- UI-компоненты;
- `ViewModel`;
- `UiState`;
- `UiEvent` или обработка пользовательских действий.

### Задача слоя
UI-слой должен:
- отображать состояние;
- отправлять пользовательские действия в `ViewModel`;
- не содержать сетевой логики;
- не работать с БД напрямую;
- не содержать бизнес-правила уровня приложения.

### Примеры задач UI
- показать список бумаг;
- показать экран добавления бумаги;
- отобразить ошибку или пустое состояние;
- показать результат анализа от `GigaChat`.

---

## 3.2 Domain layer

### Что входит
- доменные модели;
- `UseCase`;
- интерфейсы репозиториев при желании;
- бизнес-правила приложения.

### Задача слоя
Domain-слой должен описывать, **что делает приложение**, а не **как именно это реализовано технически**.

### Примеры use cases
- `AddSecurityByIsinUseCase`
- `RemoveSecurityUseCase`
- `RefreshSecurityUseCase`
- `RefreshAllSecuritiesUseCase`
- `GetSecurityDetailsUseCase`
- `ObserveSavedSecuritiesUseCase`
- `RequestAiAnalysisUseCase`
- `ObserveFilterUseCase`
- `SetFilterUseCase`

### Почему это важно
Именно здесь удобно хранить правила:
- нельзя добавить бумагу дважды;
- максимум 50 бумаг;
- сначала поиск по `ISIN`, потом работа по `SECID`;
- бумага может быть акцией или облигацией;
- AI-анализ должен запускаться вручную;
- автообновление и ручное обновление не должны конфликтовать.

---

## 3.3 Data layer

### Что входит
- API-клиенты;
- DTO;
- `Room` entities и `DAO`;
- data sources;
- реализации репозиториев;
- мапперы между DTO / Entity / Domain.

### Задача слоя
Data-слой отвечает за техническую реализацию доступа к данным:
- как отправить запрос к `MOEX ISS API`;
- как сохранить данные в `Room`;
- как прочитать фильтр из `DataStore`;
- как получить ответ от `GigaChat`.

### Важное правило
Data-слой можно менять без переписывания UI.

Например:
- можно заменить формат хранения фильтра;
- можно поменять сетевой клиент;
- можно изменить стратегию кэширования;
- можно внедрить мок-источник данных для тестов.

---

## 3.4 DI layer

### Что входит
- провайдеры зависимостей;
- модули `Hilt` или `Koin`;
- wiring для `Room`, `Retrofit`, `Repository`, `UseCase`.

### Задача слоя
Собрать приложение из зависимостей в одном месте, чтобы они не создавались хаотично по всему проекту.

---

## 3.5 Util layer

### Что входит
- форматтеры;
- константы;
- result wrappers;
- общие расширения;
- валидаторы.

### Примеры
- форматирование цены;
- форматирование даты обновления;
- валидация `ISIN`;
- типизированные ошибки;
- сетевые utility-функции.

---

## 4. Почему именно MVVM + Repository + UseCase

## 4.1 Почему `MVVM`

`MVVM` хорошо подходит для `Android + Jetpack Compose`, потому что:
- `ViewModel` удобно переживает lifecycle;
- `Compose` хорошо работает с `StateFlow` / `UiState`;
- UI остаётся декларативным;
- логика состояния не утекает в `Activity`.

### Роль `ViewModel`
`ViewModel` должна:
- получать данные через use cases;
- преобразовывать их в `UiState`;
- обрабатывать пользовательские действия;
- управлять загрузкой, ошибками и пустыми состояниями.

`ViewModel` не должна:
- напрямую ходить в `Retrofit`;
- напрямую работать с `Room DAO`;
- содержать всю бизнес-логику приложения.

---

## 4.2 Почему `Repository`

`Repository` нужен как единая точка доступа к данным.

Он скрывает от `ViewModel` и `UseCase` такие детали:
- из сети пришли данные или из БД;
- как именно работает `MOEX ISS API`;
- как выбирается `SECID/BOARDID`;
- как кэшируются котировки;
- где хранится фильтр пользователя.

### Пример пользы
Для UI не важно, откуда пришёл список бумаг:
- из `Room`;
- после синхронизации с `MOEX`;
- из тестового fake-репозитория.

UI просто получает данные от `UseCase`.

---

## 4.3 Почему `UseCase`

`UseCase` нужен, когда операция — это не просто один вызов метода, а отдельный бизнес-сценарий.

Примеры:
- добавить бумагу по `ISIN`;
- обновить все бумаги;
- получить детальную информацию;
- запросить AI-анализ;
- сохранить выбранный фильтр.

### Польза
- логика становится явной;
- её проще тестировать;
- она не размазывается по `ViewModel`;
- её можно переиспользовать в нескольких экранах.

---

## 5. Рекомендуемая структура папок

Ниже — рекомендуемая структура внутри `app/src/main/java/com/moexmonitor/app/`.

```text
com/moexmonitor/app/
├── MainActivity.kt
├── MoexMonitorApp.kt
│
├── di/
│   ├── AppModule.kt
│   ├── DatabaseModule.kt
│   ├── NetworkModule.kt
│   ├── RepositoryModule.kt
│   └── UseCaseModule.kt
│
├── data/
│   ├── api/
│   │   ├── moex/
│   │   │   ├── MoexApi.kt
│   │   │   ├── MoexSearchApi.kt
│   │   │   ├── dto/
│   │   │   │   ├── MoexSearchResponseDto.kt
│   │   │   │   ├── MoexSecurityResponseDto.kt
│   │   │   │   ├── MoexHistoryResponseDto.kt
│   │   │   │   └── MoexCandlesResponseDto.kt
│   │   │   └── mapper/
│   │   │       ├── MoexTableMapper.kt
│   │   │       ├── MoexSearchMapper.kt
│   │   │       └── MoexMarketDataMapper.kt
│   │   │
│   │   └── gigachat/
│   │       ├── GigaChatApi.kt
│   │       ├── dto/
│   │       │   ├── GigaChatRequestDto.kt
│   │       │   └── GigaChatResponseDto.kt
│   │       └── mapper/
│   │           └── GigaChatMapper.kt
│   │
│   ├── db/
│   │   ├── AppDatabase.kt
│   │   ├── entity/
│   │   │   ├── SecurityEntity.kt
│   │   │   ├── PriceSnapshotEntity.kt
│   │   │   └── AiAnalysisEntity.kt
│   │   ├── dao/
│   │   │   ├── SecurityDao.kt
│   │   │   ├── PriceSnapshotDao.kt
│   │   │   └── AiAnalysisDao.kt
│   │   └── mapper/
│   │       ├── SecurityEntityMapper.kt
│   │       ├── PriceSnapshotEntityMapper.kt
│   │       └── AiAnalysisEntityMapper.kt
│   │
│   ├── datastore/
│   │   ├── UserPreferencesDataStore.kt
│   │   └── PreferencesKeys.kt
│   │
│   ├── datasource/
│   │   ├── remote/
│   │   │   ├── MoexRemoteDataSource.kt
│   │   │   └── GigaChatRemoteDataSource.kt
│   │   └── local/
│   │       ├── SecurityLocalDataSource.kt
│   │       ├── PriceLocalDataSource.kt
│   │       ├── AiAnalysisLocalDataSource.kt
│   │       └── PreferencesLocalDataSource.kt
│   │
│   └── repository/
│       ├── SecuritiesRepositoryImpl.kt
│       ├── PricesRepositoryImpl.kt
│       ├── AiAnalysisRepositoryImpl.kt
│       └── UserPreferencesRepositoryImpl.kt
│
├── domain/
│   ├── model/
│   │   ├── Security.kt
│   │   ├── SecurityType.kt
│   │   ├── MarketType.kt
│   │   ├── PriceSnapshot.kt
│   │   ├── SecurityDetails.kt
│   │   ├── AiAnalysis.kt
│   │   ├── FilterType.kt
│   │   └── AppError.kt
│   │
│   ├── repository/
│   │   ├── SecuritiesRepository.kt
│   │   ├── PricesRepository.kt
│   │   ├── AiAnalysisRepository.kt
│   │   └── UserPreferencesRepository.kt
│   │
│   └── usecase/
│       ├── AddSecurityByIsinUseCase.kt
│       ├── RemoveSecurityUseCase.kt
│       ├── ObserveSavedSecuritiesUseCase.kt
│       ├── RefreshSecurityUseCase.kt
│       ├── RefreshAllSecuritiesUseCase.kt
│       ├── GetSecurityDetailsUseCase.kt
│       ├── RequestAiAnalysisUseCase.kt
│       ├── ObserveFilterUseCase.kt
│       └── SetFilterUseCase.kt
│
├── ui/
│   ├── navigation/
│   │   ├── AppNavGraph.kt
│   │   ├── Destinations.kt
│   │   └── NavArguments.kt
│   │
│   ├── screen/
│   │   ├── list/
│   │   │   ├── SecuritiesListScreen.kt
│   │   │   ├── SecuritiesListViewModel.kt
│   │   │   ├── SecuritiesListUiState.kt
│   │   │   └── SecuritiesListEvent.kt
│   │   │
│   │   ├── add/
│   │   │   ├── AddSecurityScreen.kt
│   │   │   ├── AddSecurityViewModel.kt
│   │   │   ├── AddSecurityUiState.kt
│   │   │   └── AddSecurityEvent.kt
│   │   │
│   │   ├── details/
│   │   │   ├── SecurityDetailsScreen.kt
│   │   │   ├── SecurityDetailsViewModel.kt
│   │   │   ├── SecurityDetailsUiState.kt
│   │   │   └── SecurityDetailsEvent.kt
│   │   │
│   │   └── analysis/
│   │       ├── AiAnalysisScreen.kt
│   │       ├── AiAnalysisViewModel.kt
│   │       ├── AiAnalysisUiState.kt
│   │       └── AiAnalysisEvent.kt
│   │
│   ├── component/
│   │   ├── SecurityCard.kt
│   │   ├── FilterChips.kt
│   │   ├── ErrorState.kt
│   │   ├── EmptyState.kt
│   │   ├── LoadingState.kt
│   │   └── RefreshButton.kt
│   │
│   └── theme/
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
│
└── util/
    ├── result/
    │   ├── AppResult.kt
    │   └── ErrorMapper.kt
    ├── formatter/
    │   ├── PriceFormatter.kt
    │   ├── PercentFormatter.kt
    │   └── DateTimeFormatter.kt
    ├── validation/
    │   └── IsinValidator.kt
    └── dispatcher/
        └── AppDispatchers.kt
```

---

## 6. Что где должно лежать

## 6.1 `ui/`

### Здесь лежит
- всё, что связано с отрисовкой;
- navigation;
- `Composable`;
- `ViewModel`;
- `UiState`.

### Здесь не должно лежать
- `Retrofit` вызовов;
- `Room DAO`;
- логики парсинга ответов `MOEX`;
- логики выбора бумаги по `ISIN`;
- логики сохранения в БД.

---

## 6.2 `domain/model/`

### Здесь лежат
чистые модели, с которыми удобно работать в приложении:
- `Security`
- `PriceSnapshot`
- `SecurityDetails`
- `AiAnalysis`

Это не DTO и не Entity.

### Зачем
Чтобы UI и use cases работали с удобными моделями, а не с форматом API или БД.

---

## 6.3 `domain/repository/`

### Здесь лежат
интерфейсы репозиториев, например:
- `SecuritiesRepository`
- `PricesRepository`
- `AiAnalysisRepository`
- `UserPreferencesRepository`

### Зачем
Domain зависит от абстракции, а не от конкретной реализации.

---

## 6.4 `domain/usecase/`

### Здесь лежит
логика сценариев приложения.

### Примеры
#### `AddSecurityByIsinUseCase`
Должен:
- провалидировать `ISIN`;
- проверить лимит 50;
- проверить дубликат;
- выполнить поиск в `MOEX`;
- определить `SECID`, `BOARDID`, `market`;
- сохранить бумагу в локальную БД.

#### `RefreshAllSecuritiesUseCase`
Должен:
- получить сохранённые бумаги;
- для каждой вызвать обновление;
- обработать ошибки;
- обновить timestamp синхронизации.

#### `RequestAiAnalysisUseCase`
Должен:
- взять актуальные данные бумаги;
- сформировать prompt;
- запросить `GigaChat`;
- сохранить результат в БД.

---

## 6.5 `data/api/moex/`

### Здесь лежит
всё, что связано с `MOEX ISS API`:
- `Retrofit` interface;
- DTO;
- парсеры табличных ответов;
- мапперы API -> domain/data models.

### Почему отдельная подпапка
У `MOEX` особенный формат `columns + data`, поэтому весь этот код лучше держать изолированно.

---

## 6.6 `data/api/gigachat/`

### Здесь лежит
- клиент `GigaChat`;
- DTO запроса и ответа;
- маппинг результата анализа.

Это лучше держать отдельно от `MOEX`, потому что интеграции разные по смыслу и жизненному циклу.

---

## 6.7 `data/db/`

### Здесь лежит
- `Room Database`;
- `Entity`;
- `DAO`;
- мапперы Entity -> Domain.

### Важное правило
Entity-модели не должны напрямую использоваться в UI.

---

## 6.8 `data/datasource/`

### Здесь лежит
прослойка над конкретными источниками данных.

Примеры:
- `MoexRemoteDataSource` — инкапсулирует сетевые вызовы в `MOEX`;
- `SecurityLocalDataSource` — инкапсулирует работу с `SecurityDao`;
- `PreferencesLocalDataSource` — работает с фильтром и настройками.

### Зачем это нужно
Это помогает не перегружать `Repository` техническими деталями.

---

## 6.9 `data/repository/`

### Здесь лежат
реализации domain-репозиториев.

Например:
- `SecuritiesRepositoryImpl`
- `PricesRepositoryImpl`
- `AiAnalysisRepositoryImpl`

### Их задача
Связать:
- remote data sources;
- local data sources;
- preferences;
- мапперы.

---

## 6.10 `di/`

### Здесь лежит
вся сборка зависимостей проекта.

Если используете `Hilt`, здесь будут модули:
- `NetworkModule`
- `DatabaseModule`
- `RepositoryModule`
- `UseCaseModule`

---

## 6.11 `util/`

### Здесь лежит
то, что не относится строго к одному экрану или слою.

Например:
- `IsinValidator`;
- `PriceFormatter`;
- `AppResult`;
- `ErrorMapper`;
- `AppDispatchers`.

---

## 7. Минимальный набор папок для старта MVP

Если не хочется сразу создавать весь объём структуры, можно начать с упрощённой версии.

```text
com/moexmonitor/app/
├── MainActivity.kt
├── di/
├── data/
│   ├── api/
│   ├── db/
│   ├── repository/
│   └── datastore/
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
├── ui/
│   ├── navigation/
│   ├── screen/
│   └── component/
└── util/
```

То есть на старте можно не дробить всё слишком мелко, но логические границы слоёв лучше сохранить сразу.

---

## 8. Как связаны папки между собой

Допустимые зависимости должны быть такими:

```text
ui -> domain
ui -> util

domain -> (не должен зависеть от ui)

data -> domain

di -> data + domain
```

### Что нежелательно
- `ui` напрямую зависит от `data/api`;
- `ui` напрямую зависит от `data/db`;
- `domain` зависит от `ui`;
- `domain` зависит от Android framework;
- `Composable` вызывает `Retrofit`.

---

## 9. Пример потока выполнения

## 9.1 Добавление бумаги по `ISIN`

```text
AddSecurityScreen
    -> AddSecurityViewModel
        -> AddSecurityByIsinUseCase
            -> SecuritiesRepository
                -> MoexRemoteDataSource
                -> SecurityLocalDataSource
```

### Что происходит
1. пользователь вводит `ISIN`;
2. `ViewModel` вызывает `UseCase`;
3. `UseCase` валидирует `ISIN`, проверяет лимит и дубликаты;
4. `Repository` ищет бумагу через `MOEX`;
5. `Repository` сохраняет найденную бумагу в БД;
6. UI получает обновлённое состояние.

---

## 9.2 Автообновление списка

```text
SecuritiesListScreen
    -> SecuritiesListViewModel
        -> RefreshAllSecuritiesUseCase
            -> SecuritiesRepository / PricesRepository
                -> MoexRemoteDataSource
                -> PriceLocalDataSource
```

### Что происходит
1. экран активен;
2. `ViewModel` запускает обновление;
3. `UseCase` получает список сохранённых бумаг;
4. для каждой бумаги запрашивает новые данные;
5. обновлённые snapshot'ы сохраняются в БД;
6. UI читает обновлённые данные из локального хранилища.

---

## 9.3 AI-анализ

```text
SecurityDetailsScreen
    -> SecurityDetailsViewModel
        -> RequestAiAnalysisUseCase
            -> AiAnalysisRepository
                -> GigaChatRemoteDataSource
                -> AiAnalysisLocalDataSource
```

### Что происходит
1. пользователь нажимает кнопку анализа;
2. `UseCase` собирает текущие рыночные данные;
3. строит prompt;
4. отправляет его в `GigaChat`;
5. сохраняет результат анализа в БД;
6. UI показывает новый анализ.

---

## 10. Где должны лежать тесты

Структура тестов рекомендуется такая.

```text
app/src/test/java/com/moexmonitor/app/
├── data/
│   ├── api/
│   ├── mapper/
│   └── repository/
├── domain/
│   ├── usecase/
│   └── validation/
└── util/
```

### Примеры тестов
- `data/api/` — тесты клиентов `MOEX` и `GigaChat`;
- `data/mapper/` — тесты мапперов `columns + data -> model`;
- `domain/usecase/` — тесты `AddSecurityByIsinUseCase`, `RefreshAllSecuritiesUseCase`;
- `domain/validation/` — тесты `ISIN`-валидатора.

Инструментальные UI-тесты:

```text
app/src/androidTest/java/com/moexmonitor/app/
└── ui/
    ├── list/
    ├── add/
    ├── details/
    └── analysis/
```

---

## 11. Практические правила, чтобы не переусложнить проект

### Хорошо
- держать `ViewModel` тонкой;
- выносить сценарии в `UseCase`;
- хранить маппинг отдельно;
- разделять `DTO`, `Entity`, `Domain Model`;
- использовать `Repository` как единую точку доступа к данным.

### Плохо
- вызывать `Retrofit` из `ViewModel`;
- использовать `Room Entity` прямо в UI;
- класть всю бизнес-логику в `Composable`;
- создавать слишком много абстракций без необходимости;
- делать use case для совсем тривиального геттера без пользы.

---

## 12. Практическая рекомендация именно для этого проекта

Для `MOEX Monitor` лучше использовать не перегруженную enterprise-архитектуру, а умеренно чистую структуру:
- `MVVM` для UI;
- `Repository` для доступа к данным;
- `UseCase` для значимых сценариев;
- `Room` как локальный источник истины для watchlist и snapshot'ов;
- `DataStore` для фильтра и мелких настроек;
- отдельные мапперы для `MOEX`, потому что API табличный;
- отдельный модуль/пакет для `GigaChat`, чтобы не смешивать две интеграции.

---

## 13. Что можно упростить на старте

На MVP можно не создавать всё из списка сразу.

Можно начать с:
- одного `SecuritiesRepository`;
- одного `MoexRemoteDataSource`;
- одного `SecurityDao` и одного `PriceSnapshotDao`;
- экранов `list`, `add`, `details`;
- 3–5 ключевых use cases вместо полного набора.

А потом по мере роста вынести:
- отдельный `AiAnalysisRepository`;
- отдельный `UserPreferencesRepository`;
- дополнительные мапперы;
- более тонкое разделение по пакетам.

---

## 14. Итог

Рекомендуемая архитектура для `MOEX Monitor`:

```text
MVVM + Repository + UseCase
```

потому что она:
- хорошо подходит для `Android + Compose`;
- отделяет UI от источников данных;
- упрощает тестирование;
- помогает работать с `MOEX ISS API`, `Room` и `GigaChat` без хаоса;
- позволяет начать с MVP и не ломать архитектуру при дальнейшем росте проекта.

Главная идея:

```text
UI показывает состояние.
ViewModel управляет экраном.
UseCase реализует сценарий.
Repository решает, откуда брать данные.
Data layer работает с API, БД и настройками.
```



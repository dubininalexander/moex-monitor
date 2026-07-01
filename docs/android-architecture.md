# Архитектура проекта `MOEX Monitor`

Документ описывает **текущее состояние кода**, а не целевую или плановую архитектуру. На июль 2026 проект представляет собой Android-приложение на `Jetpack Compose` с архитектурой уровня `MVVM + Repository + UseCase`, `Hilt` для DI, `Room` для локального хранения и `Retrofit` для интеграции с `MOEX ISS` и `GigaChat`.

---

## 1. Архитектурный стиль

В кодовой базе используется практичный вариант многослойной архитектуры:

```text
Compose UI
    -> ViewModel
        -> UseCase
            -> Repository interface
                -> Repository implementation
                    -> Remote / Local DataSource
                        -> Retrofit / Room
```

Это не "чистая архитектура ради чистой архитектуры", а прикладное разделение ответственности:
- `ui` отвечает за экраны, `UiState`, `UiAction`, `UiEffect`;
- `domain` хранит доменные модели, интерфейсы репозиториев и use case-сценарии;
- `data` реализует работу с API, БД, маппингом и источниками данных;
- `di` собирает граф зависимостей через `Hilt`;
- `util` содержит общие типы и утилиты, например `AppResult`.

---

## 2. Текущая структура пакетов

Актуальная структура внутри `app/src/main/java/com/moexmonitor/app/`:

```text
com/moexmonitor/app/
├── MainActivity.kt
├── MoexMonitorApplication.kt
├── data/
│   ├── api/
│   │   ├── gigachat/
│   │   └── moex/
│   ├── datasource/
│   │   ├── local/
│   │   └── remote/
│   ├── db/
│   │   ├── dao/
│   │   └── entity/
│   └── repository/
├── di/
├── domain/
│   ├── models/
│   ├── repository/
│   └── usecase/
├── ui/
│   ├── navigation/
│   ├── screen/
│   │   ├── add/
│   │   ├── details/
│   │   └── watchlist/
│   └── theme/
└── util/
```

Ключевое отличие от старых планов: в проекте **нет отдельных слоёв `datastore`, `analysis screen`, `component/` на уровне всего UI** и **нет отдельного экрана AI-анализа**. AI и график встроены прямо в экран деталей бумаги.

---

## 3. Точки входа приложения

### `MoexMonitorApplication`
Файл: `app/src/main/java/com/moexmonitor/app/MoexMonitorApplication.kt`

- помечен `@HiltAndroidApp`;
- инициализирует Hilt-граф приложения.

### `MainActivity`
Файл: `app/src/main/java/com/moexmonitor/app/MainActivity.kt`

- помечена `@AndroidEntryPoint`;
- остаётся тонким host-компонентом;
- вызывает только `MoexMonitorTheme { MoexApp() }`.

### `MoexApp`
Файл: `app/src/main/java/com/moexmonitor/app/ui/MoexApp.kt`

- создаёт `NavController` через `rememberNavController()`;
- передаёт его в `AppNavHost`.

---

## 4. Навигация и состав экранов

Файлы:
- `ui/navigation/AppNavHost.kt`
- `ui/navigation/Destinations.kt`

В приложении сейчас три маршрута:

```text
watchlist
add_security
security_details/{isin}
```

### Реально существующие экраны
- `WatchlistScreen` — главный экран списка бумаг;
- `AddSecurityScreen` — добавление бумаги по `ISIN`;
- `SecurityDetailsScreen` — детали бумаги, график свечей и AI-анализ.

### Чего сейчас нет
- отдельного `analysis/{isin}` маршрута;
- отдельного route-слоя для каждого экрана;
- многомодульной навигации.

---

## 5. Domain layer

Пакет: `app/src/main/java/com/moexmonitor/app/domain/`

### 5.1 Доменные модели

#### `SavedSecurity`
Файл: `domain/models/SavedSecurity.kt`

Главная модель приложения. Содержит:
- идентификаторы инструмента (`isin`, `secid`, `effectiveBoardId`);
- метаданные (`shortName`, `fullName`, `group`, `market`);
- тип бумаги через `SavedSecurityType`;
- рыночные данные (`lastPrice`, `changePercent`, `volumeToday` и др.);
- облигационные поля (`yield`, `couponValue`, `maturityDate` и т.д.);
- временные метки (`addedAt`, `lastResolvedAt`, `lastPriceUpdatedAt`).

#### `SavedSecurityType`
Это `sealed interface`, а не enum:
- `Share`
- `Bond`
- `Unknown(type: String)`

#### Другие модели
- `PriceCandle` — дневная свеча для графика;
- `AiAnalysisResult` — результат текстового AI-анализа.

### 5.2 Интерфейсы репозиториев

#### `SecurityRepository`
Файл: `domain/repository/SecurityRepository.kt`

Текущий контракт включает:
- `addSecurityByIsin(...)`
- `getSavedSecurities()`
- `observeSavedSecurities()`
- `getSavedSecurityByIsin(...)`
- `removeSecurity(...)`
- `refreshSecurity(...)`
- `getSecurityPriceChart(...)`
- `refreshAllSecurities()`
- `getSecuritiesCount()`

#### `GigaChatRepository`
Файл: `domain/repository/GigaChatRepository.kt`

Содержит один сценарий:
- `askGigaChat(userQuestion: String)`

### 5.3 UseCase-слой

Пакет: `domain/usecase/`

Актуальные use case-классы:
- `AddSecurityByIsinUseCase`
- `GetSavedSecuritiesUseCase`
- `GetSavedSecurityByIsinUseCase`
- `GetSecurityPriceChartUseCase`
- `ObserveSavedSecuritiesUseCase`
- `RefreshAllSecuritiesUseCase`
- `RefreshSecurityUseCase`
- `RemoveSecurityUseCase`
- `RequestAiAnalysisUseCase`
- `SmartRefreshSecuritiesUseCases`

Большинство use case-ов — тонкие обёртки над `SecurityRepository`. Исключения:
- `RequestAiAnalysisUseCase` строит prompt по `SavedSecurity` и превращает текстовый ответ в `AiAnalysisResult`;
- `SmartRefreshSecuritiesUseCases` реализует отдельную orchestration-логику параллельного обновления watchlist.

---

## 6. Data layer

Пакет: `app/src/main/java/com/moexmonitor/app/data/`

### 6.1 Remote API: MOEX

Пакет: `data/api/moex/`

#### `MoexApiInterface`
Файл: `data/api/moex/MoexApiInterface.kt`

Содержит endpoints:
- поиск бумаги по `ISIN` через `iss/securities.json`;
- получение текущих данных по облигации;
- получение текущих данных по акции;
- получение дневных свечей `candles.json`.

#### `MoexRemoteDataSource`
Файл: `data/datasource/remote/MoexRemoteDataSource.kt`

Отвечает за:
- resolve бумаги по `ISIN`;
- выбор лучшего кандидата из поисковой выдачи;
- загрузку текущих данных по `market + boardId + secId`;
- загрузку свечей для графика;
- преобразование raw-ответов `MOEX` в типизированные модели.

Для текущей цены используется discriminated union:
- `StockResponseResult.ShareResponseResult`
- `StockResponseResult.BondResponseResult`

### 6.2 Remote API: GigaChat

Пакеты:
- `data/api/gigachat/`
- `data/datasource/remote/GigaChatDataSource.kt`
- `data/repository/GigaChatRepositoryImpl.kt`

Слой GigaChat сейчас реализован отдельно от MOEX и включает:
- сетевой API сервис;
- получение access token;
- запрос ответа модели;
- кеширование токена в памяти;
- повторный запрос при `401` с принудительным обновлением токена.

### 6.3 Локальная база данных

Пакет: `data/db/`

`Room` хранит:
- сохранённые бумаги пользователя;
- последние snapshot-данные цен.

Реально используются две таблицы:
- `security_entities`
- `price_snapshot`

Подробная схема описана в `docs/database-architecture.md`.

### 6.4 Local data sources

Пакет: `data/datasource/local/`

Актуальные классы:
- `SecuritiesLocalDataSource`
- `PriceSnapshotLocalDataSource`

Они инкапсулируют вызовы `DAO` и уводят операции в `Dispatchers.IO`.

### 6.5 Repository implementations

#### `SecurityRepositoryImpl`
Файл: `data/repository/SecurityRepositoryImpl.kt`

Связывает:
- `MoexRemoteDataSource`
- `SecuritiesLocalDataSource`
- `PriceSnapshotLocalDataSource`
- data/repository мапперы

Ключевые правила, уже реализованные в коде:
- лимит watchlist — `50` бумаг;
- повторное добавление той же бумаги по `ISIN` запрещено;
- после resolve сохраняются `secid`, `market`, `effectiveBoardId`;
- refresh использует уже сохранённые идентификаторы, а не выполняет новый resolve;
- initial price snapshot сохраняется best-effort: бумага может быть сохранена, даже если первый snapshot не записался.

#### `GigaChatRepositoryImpl`
Файл: `data/repository/GigaChatRepositoryImpl.kt`

Отвечает за:
- кеширование access token в памяти;
- вызов `GigaChatDataSource`;
- retry после `401`.

---

## 7. Presentation / UI layer

Пакет: `app/src/main/java/com/moexmonitor/app/ui/`

### 7.1 Watchlist feature

Пакет: `ui/screen/watchlist/`

Основные файлы:
- `WatchlistScreen.kt`
- `WatchlistScreenContent.kt`
- `WatchlistViewModel.kt`
- `WatchlistUiState.kt`
- `WatchlistUiAction.kt`
- `WatchlistUiEffect.kt`
- `WatchlistToolbar.kt`
- `WatchlistItemsList.kt`
- `WatchlistItemCard.kt`
- `WatchlistFiltersSelected.kt`
- `WathlistStatusMessage.kt`

Что уже умеет экран:
- показывать список бумаг из `Room Flow`;
- открывать экран добавления;
- открывать экран деталей;
- удалять бумагу;
- запускать smart refresh;
- искать по названию или `ISIN`;
- фильтровать `ALL / SHARES / BONDS`;
- сортировать;
- переключать `COMPACT / DETAILED`;
- включать группировку по типу.

### 7.2 Add feature

Пакет: `ui/screen/add/`

Основные файлы:
- `AddScreenViewModel.kt`
- `AddSecurityScreen.kt`
- `AddSecurityScreenContent.kt`
- `AddScreenUiAction.kt`
- `AddScreenUiEffect.kt`
- `AddScreenUiSate.kt`

Текущий сценарий:
- пользователь вводит `ISIN`;
- `ViewModel` нормализует значение в `trim().uppercase()`;
- запускает `AddSecurityByIsinUseCase`;
- на успех показывает snackbar и возвращается назад;
- на ошибку показывает snackbar и сохраняет сообщение в state.

### 7.3 Security details feature

Пакет: `ui/screen/details/`

Основные файлы:
- `SecurityDetailsScreen.kt`
- `SecurityDetailsViewModel.kt`
- `SecurityDetailsUiState.kt`
- `SecurityDetailsUiAction.kt`
- `SecurityDetailsUiEffect.kt`
- `PriceChartUiModel.kt`

Что уже есть на экране деталей:
- загрузка бумаги по `ISIN` из navigation argument;
- ручной refresh одной бумаги;
- загрузка дневных свечей MOEX;
- переключение периода графика (`7Д`, `1М`, `3М`, `1Г`);
- zoom/pan viewport графика;
- встроенный AI-анализ через `GigaChat`;
- отображение bond-specific полей.

---

## 8. Основные потоки данных

### 8.1 Добавление бумаги

```text
AddSecurityScreen
    -> AddScreenViewModel
        -> AddSecurityByIsinUseCase
            -> SecurityRepository.addSecurityByIsin(isin)
                -> MoexRemoteDataSource.resolve + current info
                -> SecuritiesLocalDataSource.insert
                -> PriceSnapshotLocalDataSource.insert
```

### 8.2 Реактивное получение watchlist

```text
Room Flow (SavedSecurityDao + PriceSnapshotDao)
    -> SecurityRepositoryImpl.observeSavedSecurities()
        -> ObserveSavedSecuritiesUseCase
            -> WatchlistViewModel
                -> WatchlistUiState.items
                    -> WatchlistScreenContent
```

Важно: текущая реализация watchlist построена именно на `Flow`, а не на разовых повторных загрузках после каждой операции.

### 8.3 Smart refresh watchlist

```text
WatchlistScreen
    -> WatchlistViewModel
        -> SmartRefreshSecuritiesUseCases
            -> SecurityRepository.getSavedSecurities()
            -> parallel SecurityRepository.refreshSecurity(isin)
                -> snapshot updates in Room
```

Список на экране не возвращается из smart refresh напрямую. Он автоматически обновляется из `observeSavedSecurities()` после изменений в БД.

### 8.4 Детали + график + AI

```text
SecurityDetailsScreen
    -> SecurityDetailsViewModel
        -> GetSavedSecurityByIsinUseCase
        -> RefreshSecurityUseCase
        -> GetSecurityPriceChartUseCase
        -> RequestAiAnalysisUseCase
```

---

## 9. Hilt / DI layer

Пакет: `app/src/main/java/com/moexmonitor/app/di/`

Актуальные модули:
- `DatabaseModule.kt`
- `MoexApiModule.kt`
- `SecurityRepositoryModule.kt`
- `GigaChatModule.kt`
- `GigaChatNetworkModule.kt`

Через Hilt сейчас собираются:
- `Room` database и DAO;
- Retrofit для MOEX;
- Retrofit/OkHttp для GigaChat;
- биндинги интерфейсов репозиториев;
- `@HiltViewModel` для экранов.

Подробности вынесены в `docs/android-hilt-architecture.md`.

---

## 10. Что важно учитывать при работе с кодовой базой

### Уже реализовано
- `Compose`-навигация на 3 экрана;
- реактивный watchlist через `Flow`;
- smart refresh через `supervisorScope + async + awaitAll`;
- `Room` с отдельной таблицей snapshot-ов;
- график цен через MOEX candles API;
- AI-анализ в detail screen;
- Hilt DI во всём основном приложении.

### Пока отсутствует или не выделено отдельно
- `DataStore` / persistence пользовательских фильтров;
- отдельный экран AI-анализа;
- отдельный `Route`-слой для всех экранов;
- `WorkManager` / фоновое обновление вне `ViewModel`;
- полноценный offline-first sync engine;
- выделенный presentation-mapper слой для всех экранов.

---

## 11. Итог

Текущая архитектура `MOEX Monitor` — это уже не прототип с ручными вызовами, а рабочая многослойная структура с чёткими границами:

```text
Compose UI + MVVM + UseCase + Repository + Room/Retrofit + Hilt
```

Ключевая практическая формула проекта сейчас такая:

```text
UI показывает state.
ViewModel управляет экранным сценарием.
UseCase выражает операцию уровня приложения.
Repository скрывает работу с сетью и базой.
Room остаётся источником истины для watchlist.
```

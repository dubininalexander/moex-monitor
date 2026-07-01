# Архитектура UI-слоя `MOEX Monitor`

Документ описывает **текущее устройство UI-слоя** в проекте. Ранее этот файл был ориентирован на план внедрения экранов; теперь UI-слой уже реализован и состоит из трёх Compose-экранов, навигации, `ViewModel` и экранных состояний.

---

## 1. Общая схема UI-слоя

Текущая модель UI в проекте:

```text
MainActivity
    -> MoexApp
        -> AppNavHost
            -> Screen
                -> HiltViewModel
                    -> UiState + UiEffect
```

Используемый стиль:
- `Jetpack Compose` для UI;
- `MVVM` для экранной логики;
- `StateFlow` для долгоживущего состояния;
- `SharedFlow` для одноразовых эффектов;
- `Navigation Compose` для маршрутов.

---

## 2. Точки входа UI

### `MainActivity`
Файл: `app/src/main/java/com/moexmonitor/app/MainActivity.kt`

Текущая роль:
- тонкий Android host;
- `@AndroidEntryPoint`;
- вызывает `MoexMonitorTheme { MoexApp() }`.

В `MainActivity` сейчас **нет**:
- ручной сборки зависимостей;
- вызовов repository;
- временного тестового UI;
- логики экранов.

### `MoexApp`
Файл: `ui/MoexApp.kt`

Роль:
- создаёт `NavController`;
- подключает `AppNavHost`.

---

## 3. Навигация

Файлы:
- `ui/navigation/AppNavHost.kt`
- `ui/navigation/Destinations.kt`

Текущие destination-объекты:
- `WatchlistDestination`
- `AddSecurityDestination`
- `SecurityDetails`

Текущие маршруты:

```text
watchlist
add_security
security_details/{isin}
```

### Что реально передаётся между экранами
- в detail screen передаётся только `isin`;
- экран деталей сам загружает нужную бумагу через `SavedStateHandle` и `ViewModel`.

### Чего сейчас нет
- отдельного route-файла на каждый экран;
- отдельного маршрута для AI-анализа;
- вложенных графов или многоуровневой feature-навигации.

---

## 4. Текущая структура UI-пакетов

```text
ui/
├── MoexApp.kt
├── navigation/
│   ├── AppNavHost.kt
│   └── Destinations.kt
├── screen/
│   ├── add/
│   ├── details/
│   └── watchlist/
└── theme/
```

Это screen-by-feature структура, где каждый экран содержит рядом:
- `Screen`;
- `ViewModel`;
- `UiState`;
- `UiAction`;
- `UiEffect`;
- вспомогательные composable, специфичные для feature.

---

## 5. Реально существующие UI-feature

### 5.1 Watchlist
Пакет: `ui/screen/watchlist/`

Ключевые файлы:
- `WatchlistScreen.kt`
- `WatchlistScreenContent.kt`
- `WatchlistViewModel.kt`
- `WatchlistUiState.kt`
- `WatchlistUiAction.kt`
- `WatchlistUiEffect.kt`
- `WatchlistToolbar.kt`
- `WatchlistTopBar.kt`
- `WatchlistItemsList.kt`
- `WatchlistItemCard.kt`
- `WatchlistFiltersSelected.kt`
- `WathlistStatusMessage.kt`

Экран уже умеет:
- показывать список бумаг;
- открывать экран добавления;
- открывать detail screen;
- удалять бумагу;
- запускать smart refresh;
- фильтровать список;
- искать по `ISIN` или названию;
- сортировать;
- переключать вид `compact/detailed`;
- группировать список по типу бумаги.

### 5.2 Add security
Пакет: `ui/screen/add/`

Ключевые файлы:
- `AddSecurityScreen.kt`
- `AddSecurityScreenContent.kt`
- `AddScreenViewModel.kt`
- `AddScreenUiAction.kt`
- `AddScreenUiEffect.kt`
- `AddScreenUiSate.kt`

Экран реализует один целевой сценарий:
- ввод `ISIN`;
- сохранение бумаги;
- показ ошибок;
- возврат назад после успеха.

### 5.3 Security details
Пакет: `ui/screen/details/`

Ключевые файлы:
- `SecurityDetailsScreen.kt`
- `SecurityDetailsViewModel.kt`
- `SecurityDetailsUiState.kt`
- `SecurityDetailsUiAction.kt`
- `SecurityDetailsUiEffect.kt`
- `PriceChartUiModel.kt`

Экран деталей уже объединяет несколько сценариев:
- загрузка бумаги;
- ручной refresh;
- отображение всех основных полей;
- загрузка и управление графиком свечей;
- запуск AI-анализа.

---

## 6. Паттерн `Screen + ViewModel + UiState + UiEffect`

Во всех трёх feature уже используется один и тот же базовый подход:

### `Screen`
Composable-экран:
- получает `ViewModel` через `hiltViewModel()`;
- собирает `uiState` через `collectAsStateWithLifecycle()`;
- слушает `uiEffect` в `LaunchedEffect`;
- передаёт callbacks в content-компоненты.

### `ViewModel`
- обрабатывает `UiAction`;
- вызывает use case;
- обновляет `MutableStateFlow`;
- эмитит одноразовые эффекты через `MutableSharedFlow`.

### `UiState`
- хранит всё, что нужно для текущей отрисовки экрана;
- является главным источником долгоживущего экранного состояния.

### `UiEffect`
- используется для snackbar;
- используется для навигации там, где это одноразовое событие.

---

## 7. Watchlist UI-архитектура

### `WatchlistScreen`
Этот экран уже выполняет роль простого route-слоя:
- получает `WatchlistViewModel`;
- подписывается на `uiState`;
- слушает `uiEffect`;
- делегирует навигацию наружу через `onClickAddIsin` и `onOpenSecurityDetails`.

### `WatchlistViewModel`
Сейчас отвечает за:
- реактивное получение списка через `ObserveSavedSecuritiesUseCase`;
- удаление бумаги;
- smart refresh lifecycle;
- toolbar state: filter, search, sort, group, view type;
- snackbar/navigation effects.

### `WatchlistUiState`
Содержит:
- `items`;
- `isInitialLoading`;
- `errorMessage`;
- `lastRefreshAt`;
- `smartRefreshSessionState`;
- `toolbarUiState`.

### `toolbarUiState`
Содержит:
- `selectedFilter`;
- `searchQuery`;
- `sort` (`NAME`, `CHANGED`);
- `viewType` (`COMPACT`, `DETAILED`);
- `group` (`NONE`, `TYPE`).

### Особенность текущей реализации
`filteredItems` вычисляется прямо внутри `WatchlistUiState` на основе `items + toolbarUiState`.

То есть в текущем коде ещё нет отдельного presentation mapper или отдельного list ui-model слоя.

---

## 8. Add screen UI-архитектура

### `AddSecurityScreen`
- подключает `AddScreenViewModel`;
- создаёт `SnackbarHostState`;
- на `IsinSavedSucessefully` показывает snackbar и вызывает `onClickSaveIsin()`;
- на `IsinSavedError` показывает snackbar.

### `AddScreenViewModel`
Отвечает за:
- обновление введённого `ISIN`;
- простую валидацию пустой строки;
- нормализацию в `trim().uppercase()`;
- вызов `AddSecurityByIsinUseCase`;
- обновление флагов `isSaving` / `errorMessage`;
- эмиссию success/error effects.

### `AddScreenUiSate`
Текущий state минимальный:
- `enteredIsin`;
- `errorMessage`;
- `isSaving`.

Это соответствует узкому сценарию экрана и не перегружает модель состояния.

---

## 9. Security details UI-архитектура

### `SecurityDetailsScreen`
- получает `SecurityDetailsViewModel` через `hiltViewModel()`;
- слушает snackbar effects;
- передаёт callbacks в `SecurityDetailsContent`.

### `SecurityDetailsViewModel`
Это самый насыщенный ViewModel в проекте. Он отвечает за:
- чтение `isin` из `SavedStateHandle`;
- initial load бумаги;
- ручной refresh;
- загрузку свечей;
- смену периода графика;
- zoom/pan viewport;
- AI-анализ.

### `SecurityDetailsUiState`
Содержит:
- `security`;
- `isLoading`;
- `isRefreshing`;
- `isAiAnalyzing`;
- `isChartLoading`;
- `contentErrorMessage`;
- `aiErrorMessage`;
- `chartErrorMessage`;
- `priceChart`;
- `selectedChartPeriod`;
- `chartZoomLevel`;
- `chartPanOffset`;
- `aiAnalysisResult`.

### Важное отличие от старых планов
AI-анализ и график — это часть **того же detail screen**, а не отдельные feature-маршруты.

---

## 10. Что в UI-слое находится сейчас, а чего нет

### Уже есть
- Compose screens;
- `@HiltViewModel`;
- `UiState` для каждого экрана;
- `UiAction`;
- `UiEffect`;
- `collectAsStateWithLifecycle()`;
- screen-by-feature организация;
- snackbar/navigation effect handling;
- thin `MainActivity`.

### Пока нет
- выделенного `Route`-класса для каждого экрана;
- общего `ui/component/` пакета для кросс-фичевых компонентов;
- persistence UI-настроек через `DataStore`;
- отдельного presentation mapper слоя для всех screen-моделей;
- выделенного analysis screen.

Это не ошибка, а характеристика текущей стадии проекта.

---

## 11. Границы ответственности

### UI должен делать
- собирать и отображать `UiState`;
- отправлять действия пользователя в `ViewModel`;
- исполнять `UiEffect`;
- заниматься display formatting и визуальным поведением экрана.

### UI не должен делать
- напрямую вызывать `DAO`;
- напрямую вызывать `Retrofit API`;
- знать о мапперах data-слоя;
- хранить бизнес-логику repository-уровня.

### ViewModel должна делать
- владеть экранным состоянием;
- вызывать use case;
- разделять loading/content/error сценарии;
- координировать screen-level процессы вроде smart refresh.

### ViewModel не должна делать
- навигацию через `NavController` напрямую;
- рендеринг Compose UI;
- работу с `Room` и API напрямую.

---

## 12. Особенности текущего Compose-подхода

### Что уже сделано хорошо
- экраны используют lifecycle-aware сбор состояния;
- одноразовые эффекты не кладутся в persistent state;
- list UI разбит на небольшие composable в watchlist feature;
- у списков используются stable keys (`key = { it.isin }`).

### Что ещё можно улучшать дальше, но сейчас это не реализовано
- выделение route/content слоя для всех screen feature;
- упрощение очень большого `SecurityDetailsScreen.kt` на более мелкие блоки/файлы;
- отдельные UI-model для тяжёлых экранов;
- хранение пользовательских настроек watchlist между запусками.

---

## 13. Итог

Текущий UI-слой `MOEX Monitor` уже оформлен как рабочая Compose-архитектура с тремя feature-экранами:

```text
Compose + Navigation + HiltViewModel + UiState/UiEffect
```

Практически это означает:
- `MainActivity` остаётся только host-контейнером;
- каждый экран имеет свою `ViewModel`;
- `UiState` — источник долгоживущего состояния экрана;
- `UiEffect` — канал одноразовых событий;
- навигация построена вокруг `watchlist -> add -> details/{isin}`.

Именно это соответствует текущему коду проекта.

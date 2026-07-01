# Архитектура `Watchlist Explorer` в текущем Compose UI

Документ описывает **фактически реализованную** "explorer"-часть экрана watchlist. Ранее файл был ориентирован на учебный roadmap по Compose. Сейчас в коде уже есть рабочий интерактивный экран watchlist с поиском, фильтрами, сортировкой, группировкой и переключением вида.

---

## 1. Что в проекте сейчас понимается под `Watchlist Explorer`

Под `Watchlist Explorer` в текущем коде фактически понимается экран `watchlist`, который позволяет пользователю:
- искать бумаги по названию или `ISIN`;
- фильтровать список (`Все`, `Акции`, `Облигации`);
- сортировать список;
- переключать вид карточек (`compact` / `detailed`);
- включать группировку по типу;
- видеть выбранные фильтры как removable chips;
- видеть статус smart refresh;
- открывать модальный bottom sheet с настройками отображения списка.

Это уже не просто плоский список, а полноценный state-rich экран поверх одного и того же watchlist pipeline.

---

## 2. Где реализована feature

Пакет: `app/src/main/java/com/moexmonitor/app/ui/screen/watchlist/`

Основные файлы:
- `WatchlistScreen.kt`
- `WatchlistScreenContent.kt`
- `WatchlistViewModel.kt`
- `WatchlistUiState.kt`
- `WatchlistUiAction.kt`
- `WatchlistToolbar.kt`
- `WatchlistTopBar.kt`
- `WatchlistItemsList.kt`
- `WatchlistItemCard.kt`
- `WatchlistFiltersSelected.kt`
- `WathlistStatusMessage.kt`
- `FilterChip.kt`
- `SegmentButton.kt`

---

## 3. Источник данных для explorer-экрана

Explorer-часть не создаёт отдельный data pipeline.

Текущий поток данных:

```text
Room Flow
    -> SecurityRepository.observeSavedSecurities()
    -> ObserveSavedSecuritiesUseCase
    -> WatchlistViewModel
    -> WatchlistUiState.items
    -> WatchlistScreenContent
```

Explorer-функции работают **поверх уже загруженного списка** и не влияют на data-layer контракт.

Это важный архитектурный принцип текущей реализации:
- data layer отвечает за данные бумаг;
- explorer-логика живёт в presentation state.

---

## 4. Где хранится состояние explorer-фичи

### В `WatchlistViewModel`
Explorer state хранится в `toolbarUiState`, который вложен в `WatchlistUiState`.

Текущая модель:
- `selectedFilter: WatchlistSelectFilter`
- `searchQuery: String`
- `sort: WatchlistSort`
- `viewType: WatchlistViewType`
- `group: WatchlistGroup`

Это означает, что для текущего проекта:
- search/filter/sort/group/view mode считаются **screen-level state**;
- они принадлежат `ViewModel`, а не локальному composable state.

### В `Composable`
Локально в Compose сейчас хранится в основном только состояние открытия bottom sheet:
- `isFilterSheetOpen` в `WatchlistScreenContent`

То есть локальный UI state пока минимален.

---

## 5. Как строится список на экране

### `WatchlistUiState.filteredItems`
Фильтрация и сортировка сейчас вычисляются прямо внутри `WatchlistUiState`.

Текущие правила:
- поиск идёт по `fullName` и `isin`;
- фильтр применяет `ALL / SHARES / BONDS`;
- сортировка поддерживает `NAME` и `CHANGED`.

### Важная текущая деталь
`WatchlistSort.CHANGED` сейчас сортирует по `lastResolvedAt`, а не по `changePercent`.

Это не идеализированное поведение из старых планов, а реальное текущее поведение кода, и документация должна это отражать.

### `WatchlistItemsList`
Отрисовка списка строится двумя режимами:
- `WatchlistGroup.NONE` -> обычный плоский список;
- `WatchlistGroup.TYPE` -> секции `Акции / Облигации / Прочее`.

Для списка используются stable keys:

```text
key = { it.isin }
```

---

## 6. Уже реализованные explorer-возможности

### 6.1 Поиск
Реализован через `OutlinedTextField` в `WatchlistToolbar`.

Состояние:
- `toolbarUiState.searchQuery`

Действие:
- `WatchlistUiAction.SearchChanged(query)`

Текущее поведение:
- фильтрация происходит без debounce;
- поиск применяется к уже имеющемуся списку в памяти.

### 6.2 Фильтрация
Поддерживаются варианты:
- `ALL`
- `SHARES`
- `BONDS`

Действия:
- `FilterSelected(filter)`
- `FilterRemoved(filter)`

UI:
- выбор фильтра внутри bottom sheet;
- отображение выбранного фильтра в `FiltersSelectedView`.

### 6.3 Сортировка
Поддерживаются варианты:
- `NAME`
- `CHANGED`

Действия:
- `SortChanged(sort)`
- `SortRemoved`

### 6.4 Переключение вида
Поддерживаются варианты:
- `COMPACT`
- `DETAILED`

Действия:
- `ViewTypeChanged(type)`
- `ViewTypeRemoved`

Реализация визуально применяется в `WatchlistItemsList` / `WatchlistItemCard`.

### 6.5 Группировка
Поддерживаются режимы:
- `NONE`
- `TYPE`

Действия:
- `GroupChanged`
- `GroupRemoved`

Текущая группировка реализована по типам секций:
- акции;
- облигации;
- прочее.

### 6.6 Выделение активных параметров explorer
Компонент `FiltersSelectedView` показывает активные параметры как чипы с возможностью сброса:
- фильтр;
- сортировка;
- группировка;
- детальный вид.

### 6.7 Статус smart refresh на экране
`WatchlistStatusMessage` интегрирован в экран и показывает временное состояние процесса обновления.

Это тоже часть explorer-опыта: пользователь не просто видит список, а понимает текущее состояние данных.

---

## 7. Архитектурное разделение ответственности

### Data / domain layer
Отвечают за:
- состав watchlist;
- refresh данных;
- реактивный поток бумаг из `Room`.

### `WatchlistViewModel`
Отвечает за screen-level explorer state:
- search query;
- selected filter;
- sort mode;
- group mode;
- view type;
- smart refresh status.

### Compose UI
Отвечает за:
- отрисовку top bar и bottom sheet;
- поля поиска и кнопки выбора параметров;
- секции списка;
- локальный UI state открытия bottom sheet;
- отображение выбранных параметров и статусов.

Это текущее разделение хорошо соответствует реальному коду.

---

## 8. Как устроен Compose UI сейчас

### `WatchlistScreen`
Выполняет роль entry composable:
- получает `ViewModel`;
- подписывается на `uiState` и `uiEffect`;
- передаёт callbacks в `WatchlistScreenContent`.

### `WatchlistScreenContent`
Содержит высокоуровневую композицию экрана:
- `WatchlistTopBar`
- `FiltersSelectedView`
- `WatchlistStatusMessage`
- список / loading / empty / error state
- `ModalBottomSheet` с `WatchlistToolbar`

### `WatchlistToolbar`
Содержит controls explorer-фичи:
- search field;
- filter chips;
- sort buttons;
- group button;
- view type buttons.

### `WatchlistItemsList`
Содержит логику:
- группировки по типу;
- выбора между grouped и flat layout;
- передачи `viewType` в item-карточки.

---

## 9. Что соответствует старым идеям, а что пока не реализовано

### Уже соответствует духу старой концепции explorer
- search;
- filter;
- sort;
- presentation mode;
- grouping;
- richer screen state;
- разбиение экрана на несколько composable-блоков.

### Пока не реализовано
- collapsible sections;
- sticky headers;
- scroll-to-top button;
- scroll-aware toolbar transformation;
- debounce search через `LaunchedEffect`;
- `snapshotFlow`-сценарии;
- сохранение explorer-настроек между запусками;
- отдельные UI-model наподобие `WatchlistSummaryUiModel`, `WatchlistGroupUiModel`;
- локальный visual state для групп, завязанный на `rememberSaveable`.

Иначе говоря: explorer уже есть, но пока в компактной практичной версии.

---

## 10. Что важно про текущую state-модель

### Нет отдельного presentation mapper-слоя
Экран использует `SavedSecurity` почти напрямую.

### Нет отдельного summary-блока
В старых планах фигурировал summary над списком. В текущем коде такого блока нет.

### Bottom sheet — главный control surface
Управление фильтрами и режимами сейчас сосредоточено в `ModalBottomSheet`, а не в постоянно раскрытой toolbar-области.

Это одна из важных фактических особенностей текущего UI.

---

## 11. Compose-аспекты, которые уже реально используются

Несмотря на то, что учебный roadmap был шире, в текущем коде уже используются полезные Compose-паттерны:
- `collectAsStateWithLifecycle()`;
- разбиение экрана на feature-specific composable;
- `rememberSaveable` для локального UI state bottom sheet;
- `LazyColumn` со stable keys;
- декларативное переключение layout по `UiState`.

При этом advanced-темы из старого документа пока в коде почти не представлены:
- нет активного использования `LaunchedEffect` для explorer state;
- нет `derivedStateOf` вокруг scroll поведения;
- нет `snapshotFlow`;
- нет отдельного исследования `@Stable`/`@Immutable` через UI-model слой.

---

## 12. Итог

`Watchlist Explorer` в текущем проекте — это уже реализованная presentation-feature внутри `watchlist`-экрана, а не будущая идея.

Текущая практическая формула такова:

```text
Watchlist data comes from Room Flow.
Explorer behavior lives in WatchlistUiState + WatchlistViewModel.
Compose renders list mode, filters, search, grouping and status.
```

То есть сейчас экран watchlist уже предоставляет:
- интерактивный поиск;
- фильтрацию;
- сортировку;
- группировку;
- переключение вида;
- статус умного обновления.

Именно это и есть актуальная архитектура `Watchlist Explorer` в коде `MOEX Monitor`.

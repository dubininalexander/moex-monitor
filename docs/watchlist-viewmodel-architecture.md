# Архитектура `WatchlistViewModel`

Документ фиксирует **текущее устройство** `WatchlistViewModel` в проекте `MOEX Monitor`. Ранее документ описывал план первой реализации; сейчас `WatchlistViewModel` уже является рабочим центром управления главным экраном приложения.

---

## 1. Где находится `WatchlistViewModel`

Файл:

```text
app/src/main/java/com/moexmonitor/app/ui/screen/watchlist/WatchlistViewModel.kt
```

Класс помечен:

```text
@HiltViewModel
class WatchlistViewModel @Inject constructor(...)
```

Это означает, что lifecycle `ViewModel` управляется Hilt/Android, а зависимости приходят через constructor injection.

---

## 2. Место `WatchlistViewModel` в архитектуре

Текущая цепочка для главного экрана:

```text
WatchlistScreen
    -> WatchlistViewModel
        -> ObserveSavedSecuritiesUseCase
        -> RemoveSecurityUseCase
        -> SmartRefreshSecuritiesUseCases
```

Внутри use case-слоя данные дальше идут в `SecurityRepository` и `Room`/`MOEX`.

Главное правило по-прежнему соблюдается:
- `WatchlistViewModel` не работает напрямую с `DAO`;
- не вызывает `Retrofit`;
- не зависит от `NavController`;
- не знает реализации repository.

---

## 3. Реальные зависимости `WatchlistViewModel`

На текущий момент `WatchlistViewModel` получает три зависимости:

### `ObserveSavedSecuritiesUseCase`
Используется для:
- подписки на реактивный список бумаг;
- initial loading;
- автоматического обновления UI после add/remove/refresh, так как источник истины — `Room Flow`.

### `RemoveSecurityUseCase`
Используется для:
- удаления бумаги из watchlist;
- показа snackbar с результатом удаления.

### `SmartRefreshSecuritiesUseCases`
Используется для:
- запуска smart refresh сессии;
- получения статусов `Started / InProgress / Finished / Failed`.

### Что важно
В текущем коде `WatchlistViewModel` **не использует**:
- `GetSavedSecuritiesUseCase`;
- `RefreshAllSecuritiesUseCase`.

Это логично, потому что экран уже переведён на реактивную модель через `ObserveSavedSecuritiesUseCase`, а refresh работает через отдельный smart refresh use case.

---

## 4. Публичный API `WatchlistViewModel`

### `uiState`

```text
val uiState: StateFlow<WatchlistUiState>
```

Это основной источник экранного состояния.

### `uiEffect`

```text
val uiEffect = _uiEffect.asSharedFlow()
```

Используется для:
- навигации;
- snackbar-сообщений.

### `onAction(action)`

```text
fun onAction(action: WatchlistUiAction)
```

Это единственная публичная входная точка для действий пользователя.

Такой API делает `ViewModel` компактной и тестируемой.

---

## 5. Текущая модель `WatchlistUiState`

`WatchlistViewModel` управляет одним главным state-классом: `WatchlistUiState`.

Текущие поля состояния:
- `items: List<SavedSecurity>`
- `isInitialLoading: Boolean`
- `errorMessage: String?`
- `lastRefreshAt: Long?`
- `smartRefreshSessionState: SmartRefreshSessionState`
- `toolbarUiState: WatchlistToolbarUiState`

### Вложенный `toolbarUiState`
Содержит:
- `selectedFilter`
- `searchQuery`
- `sort`
- `viewType`
- `group`

### Вложенный `smartRefreshSessionState`
Содержит:
- `smartRefreshSessionStatus: SmartRefreshSessionStatus?`
- `smartRefreshStatusMessage: String?`

Это означает, что `WatchlistViewModel` сегодня владеет не только данными списка, но и всем screen-level состоянием explorer-фичи и процесса smart refresh.

---

## 6. Как `WatchlistViewModel` получает список бумаг

В `init` `ViewModel` сразу запускает подписку на `ObserveSavedSecuritiesUseCase()`.

Текущий алгоритм:
1. при старте ставит `isInitialLoading = true` через `onStart`;
2. подписывается на `Flow<List<SavedSecurity>>`;
3. при каждом новом значении обновляет `items`, сбрасывает `errorMessage` и выключает `isInitialLoading`;
4. при ошибке пишет сообщение в `errorMessage`.

Практический вывод:
- список watchlist больше не требует ручной перезагрузки после каждой операции;
- изменения в БД автоматически приезжают в UI.

Это одно из главных отличий текущей архитектуры от старых планов.

---

## 7. Какие действия `WatchlistViewModel` обрабатывает сейчас

Актуальный `WatchlistUiAction` включает:
- `AddClicked`
- `SmartRefreshClicked`
- `SecurityClicked(isin)`
- `RemoveClicked(isin)`
- `FilterSelected(filter)`
- `FilterRemoved(filter)`
- `SearchChanged(query)`
- `SortChanged(sort)`
- `SortRemoved`
- `ViewTypeChanged(type)`
- `ViewTypeRemoved`
- `GroupChanged`
- `GroupRemoved`

Это отражает тот факт, что `WatchlistViewModel` сейчас управляет не только loading/navigation, но и всей explorer-конфигурацией экрана.

---

## 8. Навигационные и одноразовые эффекты

`WatchlistUiEffect` сейчас содержит:
- `NavigateToAddSecurity`
- `NavigateToSecurityDetails(isin)`
- `ShowSnackbar(message)`

### Как `ViewModel` их использует

#### `AddClicked`
Эмитит:

```text
NavigateToAddSecurity
```

#### `SecurityClicked(isin)`
Эмитит:

```text
NavigateToSecurityDetails(isin)
```

#### Ошибки и операции
Использует:

```text
ShowSnackbar(message)
```

### Что важно
`WatchlistViewModel` не знает про `NavController`. Она только сообщает UI, какой одноразовый эффект нужно выполнить.

---

## 9. Как `WatchlistViewModel` управляет explorer-state

### Фильтрация
Метод `handleFilterAction(...)` меняет `toolbarUiState.selectedFilter`.

Также поддерживается снятие фильтра через `handleFilterRemoved(...)`.

### Поиск
`handleSearchChanged(query)` обновляет `toolbarUiState.searchQuery`.

### Сортировка
Поддерживаются:
- `handleSortChanged(sort)`
- `handleSortRemoved()`

### Вид списка
Поддерживаются:
- `handleViewTypeChanged(type)`
- `handleViewTypeRemoved()`

### Группировка
Поддерживаются:
- `handleGroupChange()`
- `handleGroupRemoved()`

Это screen-level состояние не живёт локально внутри composable и централизовано управляется `ViewModel`.

---

## 10. Удаление бумаги

Обработчик:
- `removeHandle(action: WatchlistUiAction.RemoveClicked)`

Алгоритм:
1. вызывается `RemoveSecurityUseCase(isin)`;
2. на успех эмитится snackbar `ISIN ... удалён`;
3. на ошибку эмитится snackbar `Ошибка при удалении`.

### Почему после удаления не требуется ручной reload
Потому что список уже подписан на `ObserveSavedSecuritiesUseCase`, и изменения в `Room` автоматически отражаются в `items`.

---

## 11. Smart refresh внутри `WatchlistViewModel`

Это самая важная часть текущей `WatchlistViewModel`.

### Внутренние поля
- `smartRefreshJob: Job?`
- `smartRefreshStatusHideJob: Job?`

### Текущий UX-сценарий
При `SmartRefreshClicked`:
- если активной сессии нет -> старт smart refresh;
- если сессия уже идёт -> повторное нажатие отменяет её.

Иначе говоря, текущее поведение — **toggle refresh/cancel**, а не separate refresh/cancel action model.

### Обработка статусов
`ViewModel` собирает `Flow<SmartRefreshSessionStatus>` и преобразует его в UI-сообщения:
- `Started` -> `"Запуск..."`
- `InProgress` -> `"В процессе: completed/total"`
- `Finished` -> success или partial-failure summary
- `Failed` -> message + snackbar

### Отмена
Если активная сессия уже есть, `smartRefreshJob?.cancel(...)` вызывается явно.

После этого `ViewModel`:
- записывает сообщение `"Обновление остановлено"`;
- эмитит snackbar `"Умное обновление остановлено"`;
- запускает auto-hide статуса.

### Auto-hide
Метод `scheduleSmartRefreshStatusHide()` очищает status message через 3 секунды, если статус уже не `Started` и не `InProgress`.

---

## 12. Как `WatchlistViewModel` обновляет state

`ViewModel` использует один `MutableStateFlow(WatchlistUiState())` и обновляет его через `.update { current -> current.copy(...) }`.

Это значит:
- нет набора независимых `mutableStateOf`;
- нет нескольких несвязанных источников истины;
- состояние экрана всегда задаётся одним snapshot-объектом.

Это особенно хорошо сочетается с Compose.

---

## 13. Обработка ошибок

### Ошибка initial load
Если падает `observeSavedSecurities()`:
- `isInitialLoading = false`
- `errorMessage = error.message`

Если список при этом пуст, UI показывает экран ошибки загрузки.

### Ошибка удаления
Не записывается в долгоживущий `errorMessage`, а идёт через snackbar.

### Ошибка smart refresh
Если use case вернул `Failed` или произошло неожиданное исключение при collect:
- сообщение попадает в состояние smart refresh;
- может быть обновлён `errorMessage`;
- эмитится snackbar.

Практически `WatchlistViewModel` уже различает:
- blocking ошибку начальной загрузки;
- non-blocking ошибки действий пользователя.

---

## 14. Что `WatchlistViewModel` сейчас не делает

Несмотря на расширение responsibilities, `ViewModel` по-прежнему не должна:
- работать с `NavController`;
- напрямую обращаться к `SecurityRepository`;
- напрямую работать с `Room`;
- строить Compose-разметку;
- хранить `LazyListState` или другие Compose-специфичные UI-объекты.

Также в текущем коде `WatchlistViewModel` **не делает**:
- persistence фильтров между запусками;
- scroll-aware UI logic;
- paging;
- per-item local visual state.

---

## 15. Что изменилось по сравнению со старым планом

### Планировалось раньше
- first version через `GetSavedSecuritiesUseCase` и ручной reload;
- простой `RefreshClicked` с bulk refresh;
- минимум toolbar state.

### Сейчас по факту
- данные списка приходят реактивно через `ObserveSavedSecuritiesUseCase`;
- refresh построен вокруг `SmartRefreshSecuritiesUseCases`;
- `WatchlistViewModel` уже хранит search/filter/sort/group/view state;
- экран работает как полноценный interactive explorer.

Это и есть актуальная архитектурная реальность проекта.

---

## 16. Итог

`WatchlistViewModel` в текущем коде — это не просто минимальный загрузчик списка, а полноценный screen-level orchestrator для главного экрана:
- подписывается на реактивный watchlist;
- управляет explorer-state;
- обрабатывает удаление;
- управляет smart refresh сессией;
- эмитит навигационные и snackbar-эффекты.

Текущая практическая формула выглядит так:

```text
WatchlistViewModel owns:
- watchlist state,
- explorer controls state,
- smart refresh lifecycle,
- one-shot effects.
```

Именно такое описание соответствует нынешнему коду `MOEX Monitor`.

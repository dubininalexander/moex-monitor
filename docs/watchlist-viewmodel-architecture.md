# Архитектура `WatchlistViewModel`

## Цель документа
Этот документ фиксирует рекомендуемую архитектуру `WatchlistViewModel` для проекта `MOEX Monitor`.

Документ нужен как практическая спецификация перед реализацией первого реального `ViewModel` в UI-слое. Он описывает:
- роль `WatchlistViewModel`;
- её место в общей архитектуре;
- зависимости;
- структуру публичного API;
- правила работы с `UiState`, `UiAction`, `UiEffect`;
- сценарии загрузки, refresh и навигации;
- границы ответственности.

Код в документе не является реализацией, а служит ориентиром для ручной разработки.

---

## 1. Зачем нужна отдельная `WatchlistViewModel`

После появления:
- `SecurityRepository`;
- use case-слоя;
- `WatchlistUiState`;
- `WatchlistUiAction`;
- `WatchlistUiEffect`;
- `AppNavHost` и `WatchlistScreen`;

следующий логичный шаг — выделить отдельную `WatchlistViewModel`, которая станет центром управления главным экраном watchlist.

Без отдельной `ViewModel` логика быстро начинает расползаться:
- часть находится в `Composable`;
- часть — в navigation callbacks;
- часть — в `Activity`;
- часть — в произвольных локальных `mutableStateOf`.

`WatchlistViewModel` нужна, чтобы:
- держать экранное состояние в одном месте;
- централизованно обрабатывать действия пользователя;
- вызывать use cases;
- управлять loading/refresh/error;
- выдавать разовые эффекты навигации и сообщений;
- подготовить экран к росту: автообновлению, фильтрам, удалению, деталям.

---

## 2. Место `WatchlistViewModel` в архитектуре

Рекомендуемая цепочка зависимостей для watchlist screen:

```text
WatchlistScreen
    -> WatchlistViewModel
        -> GetSavedSecuritiesUseCase
        -> RefreshAllSecuritiesUseCase
        -> RemoveSecurityUseCase
```

В будущем возможно расширение:

```text
WatchlistScreen
    -> WatchlistViewModel
        -> GetSavedSecuritiesUseCase
        -> RefreshAllSecuritiesUseCase
        -> RemoveSecurityUseCase
        -> ObserveSavedSecuritiesUseCase
        -> ObserveFilterUseCase
```

### Главное правило
`WatchlistViewModel` не должна знать:
- про `Room DAO`;
- про `AppDatabase`;
- про `Retrofit`;
- про `MOEX` raw parser-ы;
- про repository implementation details.

Она должна зависеть только от `UseCase` и работать с domain/UI-моделями.

---

## 3. Главная ответственность `WatchlistViewModel`

`WatchlistViewModel` отвечает за экран watchlist как за законченный пользовательский сценарий.

### Что должна делать
- загружать список сохранённых бумаг;
- отдавать список в `WatchlistUiState`;
- обрабатывать pull-to-refresh / refresh по кнопке;
- обрабатывать нажатие на бумагу;
- обрабатывать переход к экрану добавления;
- формировать одноразовые эффекты навигации и snackbar-сообщений;
- различать initial loading и refresh loading;
- уметь перезагрузить список после возврата с add screen;
- в будущем — запускать periodic refresh.

### Чего делать не должна
- напрямую навигировать через `NavController`;
- напрямую ходить в базу данных;
- напрямую вызывать API;
- форматировать UI-разметку;
- содержать код Compose UI;
- содержать логику отрисовки карточек списка.

---

## 4. Зависимости `WatchlistViewModel`

На текущем этапе рекомендуется зависеть от трёх use cases:

### 4.1 `GetSavedSecuritiesUseCase`
Нужен для:
- initial load;
- повторной загрузки списка после refresh;
- повторной загрузки после удаления;
- повторной загрузки после возврата с add screen.

### 4.2 `RefreshAllSecuritiesUseCase`
Нужен для:
- ручного обновления всех бумаг;
- будущего автообновления.

### 4.3 `RemoveSecurityUseCase`
Нужен для:
- удаления бумаги из списка.

### Опционально позже
Позже можно добавить:
- `ObserveSavedSecuritiesUseCase` — если watchlist станет реактивным через `Flow`;
- `ObserveFilterUseCase`;
- `SetFilterUseCase`;
- `RefreshSecurityUseCase` — если появится item-level refresh в списке.

---

## 5. Какой должен быть публичный API `WatchlistViewModel`

На первом этапе публичный API должен быть минимальным и понятным.

### 5.1 State
`ViewModel` должна публиковать текущее состояние экрана наружу.

Рекомендуемый смысл:

```text
val uiState: StateFlow<WatchlistUiState>
```

### 5.2 Effect
`ViewModel` должна отдельно публиковать одноразовые события.

Рекомендуемый смысл:

```text
val uiEffect: Flow<WatchlistUiEffect>
```

или:

```text
val uiEffect: SharedFlow<WatchlistUiEffect>
```

### 5.3 Обработка действий
Рекомендуется единая входная точка для действий пользователя.

Рекомендуемый смысл:

```text
fun onAction(action: WatchlistUiAction)
```

Это позволяет:
- не разносить логику по множеству публичных методов;
- легко тестировать `ViewModel`;
- централизованно маршрутизировать действия.

---

## 6. Почему `onAction(...)` лучше множества публичных методов

Технически можно сделать так:
- `onAddClicked()`;
- `onRefreshClicked()`;
- `onSecurityClicked(isin)`.

Но для watchlist screen единый `onAction(...)` обычно удобнее.

### Польза
- один вход в `ViewModel`;
- все действия описаны типизированно в `WatchlistUiAction`;
- проще писать unit tests;
- проще расширять экран новыми сценариями;
- `Composable` становится декларативнее.

### Концептуально

```text
WatchlistScreen
    -> onAction(AddClicked)
    -> onAction(RefreshClicked)
    -> onAction(SecurityClicked(isin))
```

---

## 7. Как `WatchlistViewModel` должна работать с `UiState`

### Базовая идея
`WatchlistUiState` — это единый снимок того, что экран должен показывать сейчас.

Текущее состояние watchlist уже хорошо ложится на следующие поля:
- `items`;
- `isInitialLoading`;
- `isRefreshing`;
- `errorMessage`;
- `lastRefreshAt`.

### Что это значит практически
`ViewModel` не должна держать:
- отдельный `var items`;
- отдельный `var isLoading`;
- отдельный `var refreshError`;
- и параллельно ещё один источник истины.

Источником истины для экрана должен быть именно `WatchlistUiState`.

---

## 8. Начальное состояние `WatchlistUiState`

На первом экране разумно стартовать так:
- `items = emptyList()`;
- `isInitialLoading = true`;
- `isRefreshing = false`;
- `errorMessage = null`;
- `lastRefreshAt = null`.

### Почему initial loading лучше отделять от refresh
Потому что это два разных UX-сценария:

#### Initial loading
Экран открывается впервые и ещё не знает, что показать.

#### Refresh
Экран уже показывает список, но пользователь хочет обновить данные.

UI обычно отображает их по-разному:
- initial loading — full screen progress;
- refresh — pull-to-refresh spinner / индикатор в top bar / кнопка loading.

---

## 9. Как `WatchlistViewModel` должна работать с `UiEffect`

`WatchlistUiEffect` нужен для одноразовых событий.

Текущий набор эффектов для watchlist уже выглядит правильно:
- `NavigateToAddSecurity`;
- `NavigateToSecurityDetails(isin)`;
- `ShowSnackbar(message)`.

### Что важно
`ViewModel` не должна сама выполнять навигацию.

Она должна только эмитить эффект:

```text
NavigateToAddSecurity
```

А уже `Route`/экран или host-уровень выполняет:
- `navController.navigate(...)`;
- `snackbarHostState.showSnackbar(...)`.

### Почему это важно
Так `ViewModel` не зависит от Android navigation API и остаётся проще для тестирования.

---

## 10. Базовые пользовательские сценарии `WatchlistViewModel`

## 10.1 Initial load

### Что происходит
1. `ViewModel` создаётся;
2. запускает загрузку списка;
3. вызывает `GetSavedSecuritiesUseCase()`;
4. получает результат;
5. обновляет `uiState`.

### Успех
- `items` заполняются;
- `isInitialLoading = false`;
- `errorMessage = null`.

### Ошибка
- `isInitialLoading = false`;
- `errorMessage` заполняется;
- `items` остаются пустыми.

### Практический вывод
Initial load можно запускать:
- в `init { ... }`;
- либо через отдельный internal метод `loadSecurities()`.

---

## 10.2 Refresh list

### Источник действия
`WatchlistUiAction.RefreshClicked`

### Что делает `ViewModel`
1. проверяет, не идёт ли уже refresh;
2. переводит `isRefreshing = true`;
3. вызывает `RefreshAllSecuritiesUseCase()`;
4. затем повторно загружает список через `GetSavedSecuritiesUseCase()`;
5. обновляет `lastRefreshAt` при успехе;
6. при ошибке может выдать `ShowSnackbar(...)`.

### Почему после refresh стоит снова читать список
Потому что current repository контракт пока не реактивный через `Flow`.

То есть даже если repository обновил БД, `ViewModel` всё равно должна явно перечитать актуальные данные.

---

## 10.3 Нажатие на кнопку добавления

### Источник действия
`WatchlistUiAction.AddClicked`

### Что делает `ViewModel`
Не меняет `uiState`, а эмитит:

```text
WatchlistUiEffect.NavigateToAddSecurity
```

### Почему это effect, а не state
Потому что переход на другой экран — это одноразовое действие, а не устойчивое состояние watchlist.

---

## 10.4 Нажатие на бумагу в списке

### Источник действия
`WatchlistUiAction.SecurityClicked(isin)`

### Что делает `ViewModel`
Эмитит:

```text
WatchlistUiEffect.NavigateToSecurityDetails(isin)
```

### Почему `isin`
Потому что именно `isin` у тебя уже выбран как естественный идентификатор для навигации между экранами.

---

## 10.5 Удаление бумаги

Если на watchlist screen появится удаление, то рекомендуемый сценарий такой:

1. пользователь нажал delete;
2. `ViewModel` вызывает `RemoveSecurityUseCase(isin)`;
3. затем повторно загружает список;
4. при ошибке может показать `ShowSnackbar(...)`.

### Важно
Если удаление требует подтверждения, то подтверждение лучше моделировать отдельно:
- либо локальным UI-state для диалога;
- либо отдельным `UiEffect`/`UiAction` сценарием.

---

## 11. Как обрабатывать ошибки

На watchlist screen полезно различать хотя бы два типа ошибок:

### 11.1 Ошибка initial load
Это ошибка, из-за которой экран не может показать основное содержимое.

В этом случае логично:
- положить сообщение в `errorMessage`;
- показать empty/error screen;
- дать пользователю retry.

### 11.2 Ошибка refresh
Это ошибка, при которой на экране уже есть список, но обновление не удалось.

В этом случае логично:
- не ломать существующий список;
- оставить `items` как есть;
- показать `ShowSnackbar(...)`;
- выключить `isRefreshing`.

### Практический вывод
Не все ошибки нужно класть в `errorMessage` как долгоживущее состояние.
Часть ошибок лучше идти через `UiEffect.ShowSnackbar(...)`.

---

## 12. Где должен жить `Snackbar`

Очень важно: `ViewModel` не должна напрямую вызывать `SnackbarHostState.showSnackbar(...)`.

### Правильное разделение
- `ViewModel` эмитит `WatchlistUiEffect.ShowSnackbar(message)`;
- UI слой слушает `uiEffect`;
- уже UI выполняет реальный показ snackbar.

Это сохраняет архитектурную чистоту и тестируемость.

---

## 13. Нужно ли `WatchlistViewModel` знать про `NavController`

Нет.

### Почему
Если в `ViewModel` появится зависимость от `NavController`, то:
- она станет зависеть от Android UI framework;
- её будет сложнее тестировать;
- UI и navigation logic смешаются.

### Правильный вариант
`ViewModel` должна эмитить только:
- `NavigateToAddSecurity`;
- `NavigateToSecurityDetails(isin)`.

А `Route`/screen host уже выполняет фактическую навигацию.

---

## 14. Какой тип потока лучше использовать для `UiEffect`

Для `UiState` почти всегда подходит `StateFlow`.

Для `UiEffect` лучше использовать один из вариантов:
- `SharedFlow`;
- `Channel` + `receiveAsFlow()`.

### Практическая рекомендация
Для текущего проекта `SharedFlow` или `Channel` — оба допустимы.

Но архитектурно важнее не конкретный API, а правило:

```text
UiEffect не должен храниться внутри persistent screen state.
```

### Почему не `StateFlow` для эффекта
Потому что `StateFlow` хранит последнее значение, а одноразовый эффект может повторно воспроизвестись при новой подписке.

---

## 15. Нужно ли `WatchlistViewModel` сразу делать автообновление каждые 10 секунд

Архитектурно — да, это место именно в `WatchlistViewModel`.

Но practically на текущем этапе лучше не усложнять первую версию.

### Рекомендуемый порядок
1. сначала initial load;
2. потом ручной refresh;
3. потом navigation через `UiEffect`;
4. и только потом periodic refresh.

### Почему
Потому что иначе одновременно усложняются:
- lifecycle;
- concurrency;
- refresh state;
- повторные запросы;
- обработка ошибок.

Для первого рабочего `ViewModel` это лишняя нагрузка.

---

## 16. Рекомендуемая внутренняя структура `WatchlistViewModel`

На уровне идеи `ViewModel` удобно разбить на такие блоки:

### Публичное API
- `uiState`;
- `uiEffect`;
- `onAction(action)`.

### Внутренние методы
- `loadSecurities()`;
- `refreshSecurities()`;
- `handleAddClicked()`;
- `handleSecurityClicked(isin)`;
- `removeSecurity(isin)` — когда появится удаление;
- `emitEffect(effect)` — optional helper.

### Почему так удобно
- публичный API остаётся маленьким;
- сценарии разнесены по private-методам;
- проще читать код и тестировать поведение.

---

## 17. Как `WatchlistViewModel` должна обновлять state

Нужно избегать хаотичных ручных присваиваний по разным переменным.

Лучше придерживаться подхода:
- есть один mutable state holder;
- обновления делаются через копирование текущего `UiState`;
- каждое изменение явно отражает новый snapshot экрана.

### Практический смысл
Вместо набора несвязанных флагов `ViewModel` каждый раз строит новый корректный state.

Это особенно полезно для Compose.

---

## 18. Как `WatchlistViewModel` связана с `WatchlistScreen`

Рекомендуемая схема взаимодействия:

```text
WatchlistScreen
    -> user action
    -> onAction(...)
    -> WatchlistViewModel
    -> uiState update / uiEffect emission
    -> screen reacts
```

### На текущем этапе
Сейчас `WatchlistScreen` пока пустая заготовка с кнопкой.

Это нормально.

Следующий шаг — сделать так, чтобы экран:
- принимал callbacks;
- позже принимал `uiState`;
- не ходил напрямую в repository/use case.

---

## 19. Что стоит протестировать у `WatchlistViewModel`

Когда `ViewModel` будет написана, рекомендуется проверить как минимум:

### Initial load
- успешная загрузка списка;
- ошибка initial load;
- переход `isInitialLoading = true -> false`.

### Refresh
- при refresh включается `isRefreshing`;
- после refresh список перечитывается;
- при ошибке refresh список не теряется;
- snackbar effect эмитится один раз.

### Navigation
- `AddClicked` приводит к `NavigateToAddSecurity`;
- `SecurityClicked(isin)` приводит к `NavigateToSecurityDetails(isin)`.

### Удаление
- после удаления список перечитывается;
- при ошибке появляется snackbar.

---

## 20. Минимально достаточная первая версия `WatchlistViewModel`

Первая версия не должна быть перегруженной.

### Достаточно уметь
- загрузить список в `init`;
- обработать `AddClicked`;
- обработать `RefreshClicked`;
- обработать `SecurityClicked(isin)`;
- публиковать `uiState`;
- публиковать `uiEffect`.

### Чего пока можно не делать
- фильтрацию;
- автообновление;
- сложные presentation mapper-ы;
- paging;
- item-level state;
- confirm delete dialog.

---

## 21. Рекомендуемый порядок реализации

### Шаг 1
Создать `WatchlistViewModel` с зависимостями:
- `GetSavedSecuritiesUseCase`;
- `RefreshAllSecuritiesUseCase`.

### Шаг 2
Поднять `uiState` и initial loading.

### Шаг 3
Сделать `onAction(...)` и обработку:
- `AddClicked`;
- `RefreshClicked`;
- `SecurityClicked(isin)`.

### Шаг 4
Подключить `uiEffect`.

### Шаг 5
Подключить `WatchlistScreen` к `ViewModel`.

### Шаг 6
После этого добавить `RemoveSecurityUseCase`, если появится delete action.

---

## 22. Итог

`WatchlistViewModel` — это центральная точка управления экраном watchlist.

Она должна:
- получать `WatchlistUiAction`;
- обновлять `WatchlistUiState`;
- эмитить `WatchlistUiEffect`;
- вызывать `UseCase`, а не repository/API/DAO напрямую;
- различать initial loading и refresh;
- быть независимой от `NavController` и Compose UI деталей.

Главная практическая формула для текущего проекта:

```text
WatchlistScreen отправляет Action.
WatchlistViewModel обновляет State.
WatchlistViewModel эмитит Effect.
UI исполняет Effect.
```


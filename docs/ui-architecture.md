# Архитектура UI-слоя `MOEX Monitor`

## Цель документа
Этот документ фиксирует рекомендуемую архитектуру UI-слоя для проекта `MOEX Monitor` на текущем этапе развития проекта, когда уже есть:
- `Room`-слой;
- `MOEX` remote data source;
- `SecurityRepository`;
- базовый набор `UseCase`;
- `Hilt` для DI.

Документ нужен как практическая схема перед переходом от временного тестового `MainActivity` к реальному экранному слою приложения.

---

## 1. Зачем сейчас отдельно прорабатывать UI-архитектуру

На текущем этапе `data` и `domain` уже начали оформляться в устойчивую структуру:
- есть repository;
- есть use cases;
- есть DI;
- есть доменная модель `SavedSecurity`.

Но UI пока остаётся во временном виде:
- `MainActivity` одновременно является entry point и тестовым harness;
- Compose используется только как минимальная точка отрисовки;
- экранные состояния, действия пользователя и сценарии обновления ещё не выделены в отдельные сущности.

Если начать добавлять реальные экраны без общей схемы, есть риск быстро получить:
- толстый `Activity`;
- толстые `Composable`;
- сетевые/базовые вызовы из UI;
- хаотичную обработку loading/error/refresh;
- дублирование логики между экранами.

Поэтому сейчас действительно подходящий момент зафиксировать архитектуру UI-слоя.

---

## 2. Главный принцип UI-слоя

UI-слой должен отвечать на вопрос:

```text
Что показывать пользователю и как реагировать на его действия?
```

UI-слой не должен отвечать на вопросы:
- как работает `MOEX API`;
- как устроен `Room`;
- как выбрать `SECID`/`BOARDID`;
- как сохраняются snapshot'ы;
- как реализован repository.

Рекомендуемая цепочка остаётся такой:

```text
Composable -> ViewModel -> UseCase -> Repository -> DataSources
```

И обратно:

```text
DataSources -> Repository -> UseCase -> ViewModel -> UiState -> Composable
```

---

## 3. Рекомендуемый стиль UI-архитектуры

Для проекта `MOEX Monitor` на Compose лучше всего подходит следующая схема:

```text
Activity
    -> App root / NavHost
        -> Screen Route
            -> ViewModel
                -> UiState + UiEffect
                    -> Screen Content + reusable components
```

То есть:
- `MainActivity` почти ничего не знает о бизнес-логике;
- экран получает `ViewModel`;
- `ViewModel` работает только через `UseCase`;
- `Composable` читает готовый `UiState`;
- пользовательские действия уходят обратно через `UiAction` / callbacks.

---

## 4. Что должно быть в UI-слое

Рекомендуемые сущности UI-слоя:
- `navigation/` — граф навигации и destinations;
- `screen/.../` — экранные пакеты;
- `component/` — переиспользуемые UI-компоненты;
- `theme/` — тема приложения;
- `ViewModel`;
- `UiState`;
- `UiAction` или `UiEvent`;
- `UiEffect` для одноразовых эффектов.

### В UI-слое допустимо
- агрегировать состояние для экрана;
- форматировать отображение;
- решать, когда показать progress, empty state, snackbar, диалог;
- запускать use cases через `ViewModel`;
- запускать polling/refresh на уровне `ViewModel`.

### В UI-слое не должно быть
- DAO;
- вызовов `Retrofit`;
- `Room.databaseBuilder(...)`;
- raw response parser-ов `MOEX`;
- repository implementation details;
- бизнес-правил уровня data/domain.

---

## 5. Роль `MainActivity`

После перехода к полноценному UI-слою `MainActivity` должна стать очень тонкой.

### Что должно остаться в `MainActivity`
- `@AndroidEntryPoint`;
- вызов `setContent { ... }`;
- подключение темы;
- запуск корневого `MoexApp()`.

### Что должно уйти из `MainActivity`
- тестовые вызовы repository;
- очистка БД;
- ручной запуск refresh;
- временный `Button("Click me")`;
- любая логика сценариев приложения.

### Целевая форма
Концептуально `MainActivity` должна выглядеть так:

```text
MainActivity
    -> setContent
        -> MoexMonitorTheme
            -> MoexApp()
                -> AppNavHost()
```

---

## 6. Рекомендуемая структура папок UI-слоя

Для текущего проекта предлагается следующая структура:

```text
app/src/main/java/com/moexmonitor/app/ui/
├── MoexApp.kt
│
├── navigation/
│   ├── AppNavHost.kt
│   ├── Destinations.kt
│   └── NavArguments.kt
│
├── screen/
│   ├── watchlist/
│   │   ├── WatchlistScreen.kt
│   │   ├── WatchlistViewModel.kt
│   │   ├── WatchlistUiState.kt
│   │   ├── WatchlistUiAction.kt
│   │   └── WatchlistUiEffect.kt
│   │
│   ├── add/
│   │   ├── AddSecurityScreen.kt
│   │   ├── AddSecurityViewModel.kt
│   │   ├── AddSecurityUiState.kt
│   │   ├── AddSecurityUiAction.kt
│   │   └── AddSecurityUiEffect.kt
│   │
│   ├── details/
│   │   ├── SecurityDetailsRoute.kt
│   │   ├── SecurityDetailsScreen.kt
│   │   ├── SecurityDetailsViewModel.kt
│   │   ├── SecurityDetailsUiState.kt
│   │   ├── SecurityDetailsUiAction.kt
│   │   └── SecurityDetailsUiEffect.kt
│   │
│   └── analysis/
│       ├── AiAnalysisRoute.kt
│       ├── AiAnalysisScreen.kt
│       ├── AiAnalysisViewModel.kt
│       ├── AiAnalysisUiState.kt
│       ├── AiAnalysisUiAction.kt
│       └── AiAnalysisUiEffect.kt
│
├── component/
│   ├── SecurityCard.kt
│   ├── SecurityRow.kt
│   ├── LoadingState.kt
│   ├── ErrorState.kt
│   ├── EmptyState.kt
│   ├── RefreshButton.kt
│   └── ConfirmDeleteDialog.kt
│
└── theme/
    ├── Color.kt
    ├── Theme.kt
    └── Type.kt
```

### Почему именно screen-by-feature
Потому что у тебя приложение naturally разбивается по пользовательским сценариям:
- список бумаг;
- добавление бумаги;
- просмотр деталей;
- AI-анализ.

Так проще:
- локализовать код экрана в одном месте;
- уменьшить связность между разными экранами;
- поддерживать `ViewModel`, `UiState` и экран рядом;
- писать UI-тесты по feature-папкам.

---

## 7. Главный шаблон для каждого экрана

Для каждого экрана рекомендуется одинаковый набор сущностей.

На текущем этапе у тебя уже есть минимальная рабочая форма:
- `AppNavHost`;
- `Destinations`;
- `WatchlistScreen`;
- `AddSecurityScreen`.

Следующий шаг — постепенно достроить к этому `ViewModel`, `UiState`, `UiAction` и при необходимости отдельный `Route`-слой.

### `Route` (следующий этап, не обязателен сразу)
Связывает:
- navigation;
- `ViewModel`;
- сбор `StateFlow`;
- обработку `UiEffect`;
- передачу callbacks в чистый screen content.

### `Screen`
Чистый `Composable`, который:
- получает `UiState`;
- получает функции обратного вызова;
- ничего не знает о `Hilt`, `UseCase`, repository.

### `ViewModel`
Отвечает за:
- вызов use cases;
- преобразование результатов в `UiState`;
- хранение состояния экрана;
- handling пользовательских действий;
- одноразовые эффекты.

### `UiState`
Хранит всё, что нужно для отрисовки экрана.

### `UiAction`
Описывает действия пользователя.

### `UiEffect`
Описывает разовые эффекты:
- snackbar;
- навигация;
- toast;
- закрытие экрана.

---

## 8. Почему полезно разделять `Route` и `Screen`

Сейчас в проекте экраны подключаются прямо из `AppNavHost`:

```text
AppNavHost
    -> composable(WatchlistDestination.route)
        -> WatchlistScreen(...)
    -> composable(AddSecurityDestination.route)
        -> AddSecurityScreen(...)
```

Для текущей заготовки это нормально.
Отдельный `Route`-слой имеет смысл добавить позже, когда появятся `ViewModel`, `UiState`, `UiEffect` и lifecycle-aware сбор state.

Рекомендуемая схема:

```text
WatchlistRoute(
    viewModel = hiltViewModel()
)
    -> collects state/effects
    -> passes callbacks
    -> WatchlistScreen(...)
```

### Польза
`Route` содержит framework-specific код:
- `hiltViewModel()`;
- `collectAsStateWithLifecycle()`;
- `LaunchedEffect` для `UiEffect`;
- навигационные callbacks.

`Screen` остаётся более чистым и удобным для:
- preview;
- UI-тестов;
- переиспользования;
- локального рефакторинга.

Это особенно полезно в Compose-проектах, потому что делает экранный код заметно чище.

---

## 9. Рекомендуемая модель состояния

Для каждого экрана лучше держать **один главный `UiState` data class**.

### Почему один state лучше нескольких `mutableStateOf`
Потому что:
- состояние экрана становится единым;
- его проще читать и тестировать;
- меньше риск рассинхронизации полей;
- проще описывать loading/empty/error/content.

### Пример для watchlist
Концептуально состояние может включать:

```text
WatchlistUiState(
    items,
    isInitialLoading,
    isRefreshing,
    errorMessage,
    selectedFilter,
    lastRefreshAt,
)
```

### Пример для add screen

```text
AddSecurityUiState(
    isinInput,
    isSubmitting,
    inputError,
    resultMessage,
)
```

### Пример для details screen

```text
SecurityDetailsUiState(
    security,
    isLoading,
    isRefreshing,
    errorMessage,
    aiAnalysisPreview,
)
```

---

## 10. `UiAction` и `UiEffect`: нужны ли оба

Для `MOEX Monitor` рекомендую использовать оба подхода.

## 10.1 `UiAction`
Подходит для пользовательских действий, которые влияют на состояние:
- изменение input;
- нажатие refresh;
- нажатие delete;
- нажатие add;
- retry.

Обычно `Composable` вызывает:

```text
onAction(WatchlistUiAction.RefreshClicked)
```

### Почему это удобно
- все события проходят через один вход `ViewModel`;
- легче тестировать сценарии;
- экран становится декларативным.

## 10.2 `UiEffect`
Нужен для одноразовых событий, которые **не должны жить в `UiState`**:
- показать snackbar;
- перейти на другой экран;
- закрыть экран;
- открыть диалог/системный интент.

### Почему нельзя всё хранить только в `UiState`
Если положить navigation/snackbar в обычный state, они могут повторно сработать после recomposition или повторной подписки.

Поэтому:
- длительное состояние — в `UiState`;
- одноразовые эффекты — в `UiEffect`.

---

## 11. Какой тип данных хранить в `UiState`

На текущем этапе у тебя уже есть доменная модель `SavedSecurity`.

### Практическая рекомендация
Для старта можно **не усложнять** и использовать `SavedSecurity` прямо внутри `UiState`, если:
- экран просто показывает список/карточку;
- форматирование пока минимальное;
- не нужен отдельный UI-specific model.

Например:

```text
WatchlistUiState(
    items: List<SavedSecurity>
)
```

### Когда стоит вводить отдельный `UiModel`
Отдельный `UiModel` стоит вводить, если:
- нужно заранее форматировать цену/доходность;
- нужно собирать display-only поля;
- один экран показывает те же данные в сильно другой форме;
- нужно отделить domain-модель от presentation-логики.

Например позже можно прийти к:

```text
SecurityListItemUiModel(
    title,
    subtitle,
    priceText,
    changePercentText,
    changeColorType,
)
```

### Вывод для текущего этапа
Сейчас разумно начать с `SavedSecurity` напрямую, а UI-model выделить позже, когда появится реальное форматирование.

---

## 12. Рекомендуемая архитектура первого экрана: watchlist

Для `MOEX Monitor` главным экраном MVP логично сделать именно watchlist.

### Его задачи
- показать список сохранённых бумаг;
- показать пустое состояние, если список пуст;
- позволить обновить все бумаги;
- перейти к добавлению новой бумаги;
- перейти к деталям конкретной бумаги;
- удалить бумагу из списка.

### Его зависимости на уровне `ViewModel`
На первом этапе достаточно:
- `GetSavedSecuritiesUseCase`;
- `RefreshAllSecuritiesUseCase`;
- `RemoveSecurityUseCase`.

### Возможный поток работы

```text
WatchlistScreen opened
    -> ViewModel loads saved securities
    -> UiState shows list
    -> user taps refresh
    -> ViewModel calls RefreshAllSecuritiesUseCase
    -> repository updates DB
    -> ViewModel reloads state
```

### Важная практическая оговорка
Сейчас repository отдаёт snapshot данных обычным вызовом, а не `Flow`.

Поэтому на первом этапе `WatchlistViewModel` может работать так:
- при входе вызвать `GetSavedSecuritiesUseCase()`;
- после add/remove/refresh повторно вызвать `GetSavedSecuritiesUseCase()`.

Позже можно перейти на более реактивный вариант:
- `Room Flow`;
- `ObserveSavedSecuritiesUseCase`;
- автоматическое обновление UI при изменении БД.

---

## 13. Архитектура экрана добавления бумаги

Экран `add` должен быть максимально простым и понятным.

### Его задачи
- ввести `ISIN`;
- запустить добавление;
- показать loading;
- показать ошибку, если бумага не добавилась;
- после успеха закрыться или вернуться назад.

### Зависимость `ViewModel`
На первом этапе достаточно:
- `AddSecurityByIsinUseCase`.

### Где должна жить валидация
Разделение лучше такое:
- UI-слой проверяет только самые простые вещи типа пустой строки;
- основная валидация и сценарная логика — в use case/repository.

### Разовые эффекты
Для add screen особенно полезен `UiEffect`:
- `CloseScreen`;
- `ShowSnackbar("Бумага добавлена")`;
- `ShowSnackbar("Не удалось добавить бумагу")`.

---

## 14. Архитектура detail screen

Экран деталей нужен, чтобы показать:
- полное имя бумаги;
- market/type;
- текущую цену и изменение;
- для облигаций — yield/coupon/maturity;
- кнопку ручного refresh;
- кнопку запуска AI-анализа.

### Зависимости `ViewModel`
На текущем этапе достаточно:
- `GetSavedSecurityByIsinUseCase`;
- `RefreshSecurityUseCase`.

Позже добавится:
- `RequestAiAnalysisUseCase`.

### Почему detail screen важен как отдельная feature
Потому что именно здесь будет нарастать самая разная логика:
- акционные поля;
- облигационные поля;
- AI;
- ошибки загрузки;
- ручной refresh.

Поэтому лучше сразу изолировать его от watchlist screen.

---

## 15. Автообновление каждые 10 секунд: где этому жить

Это важный архитектурный вопрос именно для UI.

### Рекомендация
Для текущего проекта автообновление лучше держать на уровне `ViewModel`, а не в `Composable` и не в `Activity`.

### Почему не в `Composable`
Потому что `Composable` должен оставаться декларативным.
Если там поселить цикл polling, код быстро станет хрупким.

### Почему не в `Activity`
Потому что это уже логика конкретного экрана/сценария, а не приложения целиком.

### Хорошее место
Например:
- `WatchlistViewModel` отвечает за автообновление watchlist, пока экран активен;
- `SecurityDetailsViewModel` может отдельно обновлять одну бумагу, пока открыт detail screen.

### Практический старт
На MVP можно сделать проще:
- сначала только ручной refresh;
- потом добавить periodic refresh в `WatchlistViewModel`.

Это позволит не смешивать сразу слишком много движущихся частей.

---

## 16. Что делать с loading / empty / error

Для каждого экрана лучше заранее продумать эти 3 состояния.

### `loading`
Используется, когда:
- экран впервые загружается;
- идёт submit;
- идёт refresh одной операции.

### `empty`
Например для watchlist:
- список пуст;
- можно показать CTA: `Добавить первую бумагу`.

### `error`
Нужно различать хотя бы 2 режима:
- blocking error — экран не может показаться вообще;
- non-blocking error — список есть, но refresh не удался.

### Практический вывод
Не стоит хранить всё в одном `String? errorMessage` без понимания контекста.
На старте это допустимо, но лучше заранее понимать разницу между:
- initial loading error;
- refresh error;
- submit error.

---

## 17. Переиспользуемые UI-компоненты

Имеет смысл выделять только те компоненты, которые реально будут переиспользоваться в нескольких местах.

### Уже сейчас логично иметь
- `SecurityCard` или `SecurityRow`;
- `LoadingState`;
- `ErrorState`;
- `EmptyState`;
- `RefreshButton`.

### Не стоит слишком рано выносить
- одноразовую мелкую разметку конкретного экрана;
- компонент, который используется только в одном месте и вряд ли будет повторно нужен.

### Правило
Сначала — понятный экран.
Потом — выделение реально общих компонентов.

---

## 18. Навигация

На старте рекомендуется простая Compose Navigation-схема:

```text
watchlist -> add
watchlist -> details/{isin}
details/{isin} -> analysis/{isin}
```

### Что передавать между экранами
Для текущего проекта лучше передавать минимум аргументов.

Практически:
- в details screen передавать `isin`;
- в analysis screen тоже передавать `isin`.

А уже сам экран по `isin` догружает нужные данные через `ViewModel`.

### Почему это лучше, чем тащить весь объект
- проще nav arguments;
- меньше риска несвежих данных;
- экран всегда может получить актуальную информацию.

---

## 19. Форматирование данных в UI

UI-слой отвечает за display formatting.

### Сюда относятся
- формат цены;
- формат процентов;
- формат даты;
- текст для пустых nullable-полей;
- цвет роста/падения.

### Что не стоит делать прямо в `Composable`
Не стоит размазывать по экрану большое количество:
- `if (value != null) ... else ...`;
- `String.format(...)`;
- бизнес-веток по типу бумаги.

Лучше постепенно выносить это в:
- `util/formatter/`;
- presentation mapper;
- UI-model.

Но на старте допустимо не вводить лишний abstraction слой, пока экранов немного.

---

## 20. Тестируемость UI-слоя

Рекомендуемая стратегия тестов:

### Unit tests
Для `ViewModel`:
- проверка initial loading;
- проверка refresh;
- проверка add/remove сценариев;
- проверка переходов `UiState`;
- проверка `UiEffect`.

### UI tests
Для Compose screen:
- пустой список;
- список с элементами;
- отображение ошибки;
- ввод `ISIN`;
- нажатие кнопок.

### Почему это важно
Если `Screen` и `ViewModel` хорошо разделены, тестировать их значительно проще:
- `ViewModel` — как бизнес/состояние;
- `Composable` — как отрисовку.

---

## 21. Что уже стоит подготовить в зависимостях

Для полноценного UI-слоя в проекте, скорее всего, понадобятся дополнительные зависимости:
- `navigation-compose`;
- `lifecycle-viewmodel-compose` или использование стандартного `ViewModel` API;
- `lifecycle-runtime-compose` для `collectAsStateWithLifecycle()`;
- `androidx.hilt:hilt-navigation-compose`, если будет использоваться `hiltViewModel()` в navigation graph.

Это не обязательно подключать прямо в ту же секунду, но стоит учитывать как следующий инфраструктурный шаг перед полноценной реализацией экранов.

---

## 22. Рекомендуемый порядок реализации UI-слоя

### Шаг 1
Упростить `MainActivity` до роли host-контейнера.

### Шаг 2
В текущем проекте этот шаг уже фактически начат:

```text
ui/MoexApp.kt
ui/navigation/AppNavHost.kt
ui/navigation/Destinations.kt
ui/screen/watchlist/WatchlistScreen.kt
ui/screen/add/AddSecurityScreen.kt
```

### Шаг 3
Следующий логичный шаг — сделать:
- `WatchlistUiState`;
- `WatchlistUiAction`;
- `WatchlistViewModel`;
- `WatchlistScreen`.

### Шаг 4
Подключить в `WatchlistViewModel`:
- `GetSavedSecuritiesUseCase`;
- `RefreshAllSecuritiesUseCase`;
- `RemoveSecurityUseCase`.

### Шаг 5
Расширить `add` screen от пустой заготовки до реального сценария ввода `ISIN`.

### Шаг 6
Navigation между `watchlist` и `add` уже есть — следующим шагом сделать её state-driven.

### Шаг 7
Добавить `details` screen.

### Шаг 8
Только после этого добавлять:
- автообновление;
- фильтрацию;
- AI-analysis screen;
- polishing UI-model/formatter layer.

---

## 23. Минимально достаточная UI-архитектура для MVP

Если делать без переусложнения, то уже хорошим стартом будет такая схема:

```text
ui/
├── navigation/
├── screen/watchlist/
├── screen/add/
├── screen/details/
├── component/
└── theme/
```

С принципами:
- один экран = один `ViewModel`;
- один экран = один `UiState`;
- `Composable` не ходит в data layer;
- `ViewModel` использует use cases;
- `MainActivity` ничего не знает о repository.

Этого более чем достаточно для сильного MVP-старта.

---

## 24. Итог

Для `MOEX Monitor` UI-слой лучше строить как:

```text
Compose + MVVM + Screen-by-feature
```

с такими правилами:
- `MainActivity` — только host;
- `ViewModel` — управление экраном;
- `UseCase` — сценарии;
- `UiState` — единый источник экранного состояния;
- `UiEffect` — одноразовые эффекты;
- `Screen` — чистая декларативная отрисовка;
- navigation — отдельно;
- переиспользуемые компоненты — только по реальной необходимости.

Главная практическая рекомендация именно для текущего проекта:

```text
Сначала сделать watchlist screen как главный экран,
затем add screen,
затем details screen,
и только потом усложнять UI автообновлением, фильтрами и AI.
```



# Архитектура `Watchlist Explorer` для изучения Compose

## Цель документа
Этот документ описывает архитектуру фичи `Watchlist Explorer` для проекта `MOEX Monitor`.

Фича предлагается не только как полезное расширение экрана watchlist, но и как **практический учебный полигон для глубокого изучения Jetpack Compose**, в первую очередь:
- что такое `@Composable` и как Compose работает под капотом;
- recomposition и границы пересборки;
- `remember`, `rememberSaveable`, state hoisting;
- `LaunchedEffect`, `DisposableEffect`, `SideEffect`, `rememberCoroutineScope`;
- `derivedStateOf`, `snapshotFlow`;
- `@Stable`, `@Immutable` и стабильность параметров;
- identity элементов в `LazyColumn`, `key`, локальный item-state;
- разделение screen state, transient UI state и one-shot эффектов.

Документ фиксирует:
- продуктовую идею фичи;
- почему она хорошо подходит именно для изучения Compose;
- рекомендуемую архитектуру по слоям;
- состав screen state и локального UI state;
- список частей, на которые фичу удобно разбить;
- рекомендуемый порядок внедрения;
- вопросы, которые важно исследовать руками в процессе реализации.

Код в документе не является реализацией. Это архитектурная спецификация и учебный roadmap.

---

## 1. Что такое `Watchlist Explorer`

`Watchlist Explorer` — это расширенная версия экрана watchlist, в которой пользователь может:
- искать бумаги по названию/ISIN;
- фильтровать список по типу инструмента;
- сортировать список по разным правилам;
- группировать элементы в секции;
- сворачивать и разворачивать группы;
- переключать режим отображения карточек (`compact` / `detailed`);
- видеть summary в верхней части экрана;
- пользоваться scroll-aware UI;
- наблюдать временные UI-состояния после `smart refresh`.

### Простая формулировка
Пользователь открывает watchlist и получает не просто плоский список бумаг, а управляемый интерактивный explorer-экран.

Экран позволяет исследовать список, а разработчику даёт богатую практику по Compose state, effects и recomposition.

---

## 2. Почему именно эта фича хорошо подходит для изучения Compose

Если цель — реально понять Compose глубже, чем "рисую UI и обновляю state", нужна фича, где одновременно присутствуют:
- глобальное состояние экрана;
- локальное состояние отдельных composable;
- список с identity и ключами;
- побочные эффекты;
- вычисляемое состояние;
- временные UI-сообщения;
- скролл и реакция на него;
- разные уровни ответственности между `ViewModel` и Composable.

`Watchlist Explorer` подходит особенно хорошо, потому что в нём естественно возникают почти все эти вопросы.

### 2.1 Что можно изучить через recomposition
Фича позволит увидеть:
- пересобирается ли весь экран или только часть;
- как влияет разбиение UI на маленькие composable-функции;
- почему важно, какие параметры передаются в дочерний composable;
- как unstable input может провоцировать лишние recomposition.

### 2.2 Что можно изучить через `LaunchedEffect`
Фича даёт естественные сценарии для `LaunchedEffect`:
- debounce поиска;
- автоматический scroll-to-top после смены фильтра;
- временный highlight обновлённой бумаги;
- автоматическое скрытие временного статуса;
- реакция на изменение режима группировки.

### 2.3 Что можно изучить через `@Stable` / `@Immutable`
Появятся реальные UI-модели:
- toolbar/filter state;
- grouped list sections;
- item presentation model;
- summary model.

На них можно будет проверить:
- когда аннотации действительно полезны;
- когда достаточно просто корректного immutable `data class`;
- чем опасны mutable properties внутри supposedly stable объектов.

### 2.4 Что можно изучить через `LazyColumn` и `key`
Фича с фильтрацией, группировкой, раскрытием и сортировкой — почти идеальный кейс для понимания:
- identity элементов списка;
- почему без корректного `key` локальное item-state может "переехать" на другой элемент;
- как сохраняется expanded/collapsed state при изменении списка.

### 2.5 Что можно изучить через `derivedStateOf` и `snapshotFlow`
На этой фиче естественно появляются вычисляемые признаки:
- показывать ли кнопку `scroll to top`;
- есть ли активные фильтры;
- какой header сейчас считать активным;
- когда toolbar должен менять вид.

Это позволяет осознанно потрогать:
- `derivedStateOf`;
- `snapshotFlow`;
- взаимодействие scroll state и UI state.

---

## 3. Продуктовая ценность фичи

Даже если убрать учебную цель, `Watchlist Explorer` полезен сам по себе.

### Польза для пользователя
- удобнее работать с большим watchlist;
- легче находить нужную бумагу;
- удобнее сравнивать акции и облигации;
- можно быстро переключать presentation mode;
- экран становится более информативным без перехода в детали.

### Польза для проекта
Фича подготавливает архитектуру к следующим возможностям:
- сохранение пользовательских UI-настроек;
- избранные фильтры;
- сортировка и grouping preferences;
- drag-to-reorder;
- richer item UI;
- более сложная анимация и scroll-behavior.

---

## 4. Основная идея фичи

Рекомендуемая идея:

```text
Watchlist Explorer = interactive state-rich screen for studying Compose
```

То есть экран становится не просто местом отображения данных, а системой из нескольких уровней состояния:
- domain data из БД;
- screen-level UI state во `ViewModel`;
- local transient state в Composable;
- effect-driven side effects;
- derived state, зависящий от scroll и фильтров.

Именно это делает фичу хорошей для изучения Compose internals.

---

## 5. Рекомендуемый состав первой продуктовой версии

Для первой версии не нужно реализовывать всё сразу.

Базовый состав `Watchlist Explorer`:
- строка поиска;
- фильтр по типу инструмента;
- сортировка;
- переключатель `compact / detailed`;
- grouping по типу инструмента;
- сворачиваемые секции;
- summary-блок над списком;
- кнопка `scroll to top`;
- временное сообщение/подсветка после `smart refresh`.

### Что можно отложить на потом
- drag-to-reorder;
- сложные анимации между режимами;
- сохранение настроек на диск;
- сложную toolbar-трансформацию при scroll;
- inline charts/history.

---

## 6. Место фичи в текущей архитектуре

Рекомендуемая цепочка:

```text
WatchlistScreen
    -> WatchlistViewModel
        -> ObserveSavedSecuritiesUseCase
        -> SmartRefreshSecuritiesUseCases
```

При этом важно сохранить существующее разделение:

```text
Room Flow -> Repository.observeSavedSecurities() -> ObserveSavedSecuritiesUseCase
    -> WatchlistViewModel -> WatchlistUiState -> Compose UI
```

### Главное правило
`Watchlist Explorer` не должен становиться отдельным data-source сценарием.

Это прежде всего **presentation/state-management feature** поверх уже существующих watchlist-данных.

---

## 7. Границы ответственности по слоям

## 7.1 Repository / UseCase layer
Этот слой остаётся владельцем данных и бизнес-операций:
- список бумаг;
- обновление бумаг;
- удаление бумаг;
- reactive data flow из БД.

### Чего не должен делать data layer
- хранить UI search query;
- знать про expanded groups;
- знать про compact/detailed mode;
- знать про scroll position;
- знать про sticky headers.

---

## 7.2 `WatchlistViewModel`
`ViewModel` должна быть владельцем screen-level состояния explorer-фичи.

### Что ей подходит хранить
- текущий search query;
- выбранный filter;
- выбранный sort mode;
- текущий grouping mode;
- selected presentation mode;
- временное status message после smart refresh;
- подготовленные секции или исходные данные для их построения;
- one-shot эффекты навигации и snackbar.

### Что ей не подходит хранить
- `LazyListState`;
- локальный expand animation state composable;
- короткоживущее визуальное состояние конкретной карточки, если оно purely local;
- ссылки на Compose-specific UI objects.

---

## 7.3 Compose UI layer
UI слой должен отвечать за:
- отрисовку toolbar/search/filter controls;
- `LazyColumn` со stable keys;
- sticky headers;
- local expanded/collapsed state секций и item details, если это purely visual state;
- scroll-aware поведение;
- side effects, привязанные именно к composition/lifecycle UI.

### Важное правило
UI слой не должен:
- самостоятельно оркестрировать smart refresh;
- напрямую ходить в repository;
- принимать тяжёлые бизнес-решения по фильтрации данных на основе БД-контрактов;
- смешивать lifecycle экранного state и compose-only state без необходимости.

---

## 8. Рекомендуемая модель состояния

Фича специально хороша тем, что позволяет учиться разделять state по уровням.

## 8.1 Domain data
Это уже существующий список `SavedSecurity`.

Он должен оставаться источником истины для данных о бумагах.

---

## 8.2 Screen state во `ViewModel`
Во `ViewModel` логично хранить:
- `items` или исходный список для UI;
- `searchQuery`;
- `selectedFilter`;
- `selectedSortMode`;
- `selectedGroupingMode`;
- `presentationMode` (`compact` / `detailed`);
- `smartRefreshSessionStatus`;
- `smartRefreshStatusMessage`;
- `isInitialLoading`;
- `errorMessage`.

### Почему это screen state
Потому что это устойчивые решения пользователя и устойчивое состояние экрана, а не детали отрисовки конкретного composable.

---

## 8.3 Local UI state в Composable
Локально в composable логично хранить:
- раскрыта ли конкретная секция;
- раскрыта ли конкретная карточка;
- временную анимацию highlighted item;
- scroll position через `LazyListState`;
- видимость кнопки `scroll to top`, если она derived from scroll.

### Почему локально
Потому что это чаще всего:
- presentation detail;
- не бизнес-логика;
- не то, что обязательно должно жить во `ViewModel`.

---

## 8.4 Persistable UI state
Часть UI state можно позже сделать persistable:
- search query;
- selected filter;
- sort mode;
- presentation mode.

Для этого хорошо подходит `rememberSaveable` на раннем этапе или последующее сохранение через отдельный persistence слой настроек.

---

## 9. Compose-аспекты, которые фича должна специально раскрыть

Этот раздел — главный с учебной точки зрения.

## 9.1 `@Composable` и recomposition boundaries
Фичу нужно проектировать так, чтобы можно было увидеть:
- какие части UI пересобираются при смене search query;
- что происходит при смене scroll position;
- что происходит при раскрытии одной секции;
- как влияет разделение на `WatchlistToolbar`, `WatchlistSummary`, `WatchlistGroupSection`, `WatchlistItemRow`.

### Практический вывод
Экран полезно сознательно разбить на небольшие composable-функции с понятными параметрами.

---

## 9.2 `LaunchedEffect`
`LaunchedEffect` должен использоваться там, где нужно реагировать на изменение composition-bound state.

### Хорошие кандидаты в этой фиче
- debounce для поиска;
- scroll-to-top после смены фильтра или сортировки;
- автоскрытие transient status message;
- краткая подсветка обновлённого item;
- реакция на смену mode, если нужно асинхронное UI-действие.

### Что важно понять
- effect restart зависит от keys;
- неправильный key легко приводит к лишним перезапускам;
- `LaunchedEffect` не должен заменять normal state handling во `ViewModel`.

---

## 9.3 `DisposableEffect`
Эта фича даёт естественный повод потрогать `DisposableEffect`:
- подписка на lifecycle observer;
- временная регистрация listener-like сущности;
- логирование enter/exit specific UI mode.

### Учебный смысл
Понять разницу между:
- `LaunchedEffect` — запускает suspend side effect;
- `DisposableEffect` — setup/cleanup around composition.

---

## 9.4 `SideEffect`
Можно использовать для простых синхронных side-effect сценариев, где нужно публиковать актуальное composed state наружу.

Для первой версии это не обязательный элемент, но полезно хотя бы осознанно понять, чем он отличается от `LaunchedEffect`.

---

## 9.5 `remember`, `rememberSaveable`
Фича должна намеренно дать практику выбора:
- что хранить в `remember`;
- что в `rememberSaveable`;
- что поднимать во `ViewModel`.

Это один из ключевых учебных вопросов Compose.

---

## 9.6 `@Stable` / `@Immutable`
Эта фича особенно хороша для экспериментов со стабильностью UI-моделей.

### Какие сущности можно анализировать
- toolbar state;
- filter chip model;
- summary model;
- grouped section model;
- item presentation model.

### Что нужно проверить руками
- достаточно ли immutable data classes без аннотаций;
- когда Compose считает тип stable;
- как влияет нестабильная лямбда или объект на recomposition дочерних узлов.

### Практическое правило
Аннотации `@Stable` / `@Immutable` должны быть не декоративными, а соответствовать реальному контракту типа.

---

## 9.7 `derivedStateOf`
Фича даёт несколько хороших use cases:
- показывать ли кнопку `scroll to top`;
- активен ли хотя бы один фильтр;
- пуст ли отфильтрованный результат;
- нужно ли показывать search clear action;
- меняется ли toolbar presentation после scroll threshold.

Это хороший способ почувствовать разницу между:
- обычным вычислением в composition;
- осознанным derived state.

---

## 9.8 `snapshotFlow`
Если добавить scroll-aware поведение, можно потрогать:
- преобразование `LazyListState` в `Flow`;
- throttled scroll analytics;
- реакцию на пересечение scroll threshold.

Это уже advanced Compose-тема, и на такой фиче она выглядит естественно.

---

## 10. Рекомендуемая структура UI

Удобно мыслить экран как набор независимых composable-блоков.

Рекомендуемая структура:

```text
WatchlistScreen
    -> WatchlistToolbar
        -> SearchField
        -> FilterChips
        -> SortSelector
        -> ModeToggle
    -> WatchlistSummaryCard
    -> WatchlistStatusMessage
    -> WatchlistList
        -> WatchlistGroupHeader
        -> WatchlistGroupSection
            -> WatchlistItemRow
```

### Почему это полезно
Так проще:
- отслеживать recomposition boundaries;
- переиспользовать части экрана;
- экспериментировать со stable/unstable параметрами;
- локализовать state по composable-границам.

---

## 11. Что лучше держать как UI-модели

Чтобы экран не стал слишком тяжёлым, полезно заранее выделить presentation entities.

Например на уровне идеи:
- `WatchlistExplorerUiState`;
- `WatchlistToolbarUiState`;
- `WatchlistSummaryUiModel`;
- `WatchlistGroupUiModel`;
- `WatchlistItemUiModel`;
- `WatchlistPresentationMode`;
- `WatchlistSortMode`;
- `WatchlistGroupingMode`;
- `WatchlistFilterState`.

### Почему это полезно
Такие модели удобны для:
- Preview;
- анализа stable/immutable поведения;
- отделения raw domain data от UI-specific presentation decisions.

---

## 12. UX-сценарии, которые стоит зафиксировать заранее

## 12.1 Поиск
Пользователь вводит строку, и список фильтруется.

### Для обучения важно
- проверить debounce;
- понять, где должен жить query;
- посмотреть, как поиск влияет на recomposition списка.

---

## 12.2 Переключение фильтра
Пользователь выбирает `shares` или `bonds`.

### Для обучения важно
- понять, что считать screen state;
- проверить scroll-to-top как side effect;
- оценить, пересобирается ли весь экран или только список.

---

## 12.3 Переключение `compact / detailed`
Пользователь меняет presentation mode.

### Для обучения важно
- увидеть массовую recomposition списка;
- сравнить влияние на layout;
- проверить, что item identity не ломается.

---

## 12.4 Сворачивание/разворачивание группы
Пользователь разворачивает или скрывает секцию.

### Для обучения важно
- решить, local это state или screen-level;
- посмотреть, как ведёт себя `LazyColumn`;
- проверить сохранение состояния при фильтрации/сортировке.

---

## 12.5 Реакция на scroll
Пользователь скроллит список.

### Для обучения важно
- использовать `LazyListState`;
- изучить `derivedStateOf`;
- при желании подключить `snapshotFlow`.

---

## 12.6 Временное сообщение после smart refresh
После refresh на экране появляется временный message/highlight.

### Для обучения важно
- осознанно выбрать между `ViewModel` и composition-driven side effect;
- использовать `LaunchedEffect` или уже имеющийся screen-level orchestration.

---

## 13. На какие части удобно разбить фичу

Да, эту фичу **нужно** делать частями. Более того, именно поэтапная реализация даст лучший учебный результат.

Ниже рекомендуемая декомпозиция.

---

## Часть 1. Search + simple filter

### Состав
- search field;
- 1–2 filter chips;
- фильтрация списка на экране.

### Что изучается
- базовый Compose state;
- state hoisting;
- recomposition при изменении query;
- разделение `ViewModel` state и local state.

### Почему это хороший старт
Минимум сложности, но уже есть реальная польза и материал для анализа recomposition.

---

## Часть 2. Sort + presentation mode

### Состав
- переключение sort mode;
- переключение `compact / detailed` режима.

### Что изучается
- массовая recomposition списка;
- стабильность item-моделей;
- влияние параметров composable на пересборку.

### Практическая цель
Начать исследовать `@Stable` / `@Immutable` на реальных UI-моделях.

---

## Часть 3. Grouping + collapsible sections

### Состав
- группировка элементов;
- header у секций;
- expand/collapse групп.

### Что изучается
- `LazyColumn` + `key`;
- локальный state секций;
- сохранение identity элементов при изменении структуры списка.

### Это один из лучших этапов для Compose internals
Именно здесь начинает сильно чувствоваться, как Compose соотносит state и identity UI-узлов.

---

## Часть 4. Scroll-aware UI

### Состав
- `LazyListState`;
- кнопка `scroll to top`;
- optional sticky header behavior;
- optional toolbar transformation.

### Что изучается
- `derivedStateOf`;
- `snapshotFlow`;
- граница между composition-time вычислением и эффектом.

---

## Часть 5. `LaunchedEffect`-сценарии

### Состав
- debounce search;
- scroll-to-top после filter/sort change;
- автоскрытие transient status.

### Что изучается
- ключи `LaunchedEffect`;
- перезапуск effect;
- ошибки неправильного keying;
- различие between state update and side effect.

---

## Часть 6. `@Stable` / `@Immutable` исследование

### Состав
- выделить UI models;
- осознанно проверить их на стабильность;
- сравнить поведение без аннотаций и с аннотациями.

### Что изучается
- стабильность типов;
- стабильность параметров composable;
- влияние на recomposition.

### Важная цель
Не просто “поставить аннотацию”, а понять, когда это оправдано.

---

## Часть 7. Local item-state vs screen state

### Состав
- expandable item details;
- temporary item highlight;
- decision: local or hoisted state.

### Что изучается
- `remember`;
- `rememberSaveable`;
- state ownership;
- side effects, привязанные к конкретному item.

---

## Часть 8. Polish и осознанный Compose review

### Состав
- пройтись по recomposition behavior;
- проверить лишние unstable inputs;
- подчистить эффект-модель;
- привести названия и UI-model contracts в порядок.

### Что изучается
- Compose-полировка как отдельный навык;
- чтение UI-архитектуры не только по функционалу, но и по predictability recomposition.

---

## 14. Рекомендуемый порядок реализации

### Этап 1
Сделать минимальный explorer:
- query;
- filter;
- базовая фильтрация.

### Этап 2
Добавить sort и `compact / detailed`.

### Этап 3
Добавить grouping и collapsible sections.

### Этап 4
Добавить scroll-aware UI.

### Этап 5
Добавить `LaunchedEffect`-сценарии.

### Этап 6
Осознанно исследовать `@Stable` / `@Immutable` на UI-моделях.

### Этап 7
Добавить richer local item-state.

### Этап 8
Сделать Compose-focused cleanup и review.

---

## 15. Что особенно важно исследовать руками

Это ключевой учебный раздел.

### Про `@Composable`
- как Compose решает, что нужно пересобрать;
- действительно ли пересобирается весь экран;
- как на это влияет декомпозиция функций.

### Про recomposition
- что происходит при наборе текста в search;
- что происходит при смене filter;
- что происходит при раскрытии одной группы.

### Про `LaunchedEffect`
- почему key важен;
- что будет, если ключом сделать слишком широкий объект;
- что будет, если ключом сделать слишком узкое значение.

### Про `@Stable` / `@Immutable`
- что реально меняется в поведении;
- как Compose реагирует на unstable input;
- можно ли обойтись просто корректными immutable моделями.

### Про state ownership
- что belongs to `ViewModel`;
- что должно жить внутри composable;
- что стоит сохранять через `rememberSaveable`.

### Про список
- как работают stable keys;
- что происходит с локальным item-state при reorder/filter/group change;
- почему identity важнее, чем просто position в списке.

---

## 16. Что стоит протестировать и наблюдать

Фича особенно хорошо подходит не только для unit tests, но и для ручного наблюдения за Compose-поведением.

### Что стоит проверить
- не теряется ли expanded state при смене фильтра;
- не пересоздаётся ли лишний раз scroll state;
- корректно ли отрабатывает debounce search;
- правильно ли скрываются transient messages;
- не перезапускаются ли `LaunchedEffect` чаще, чем нужно;
- не ломается ли UI при переключении presentation mode;
- не появляются ли странности при группировке и stable keys.

### Что особенно полезно наблюдать
- какие composable пересобираются;
- какие параметры меняются слишком часто;
- какие модели можно сделать более predictable для Compose.

---

## 17. Что будет считаться хорошим результатом

Можно считать фичу архитектурно удачной, если:
- экран стал продуктово полезнее;
- state по уровням разделён осознанно;
- `ViewModel` не перегружена compose-only деталями;
- UI не утёк в data-layer ответственность;
- у списка корректная identity-модель;
- `LaunchedEffect` используется по назначению, а не как универсальный костыль;
- `@Stable` / `@Immutable` применяются осознанно;
- разработчик реально понял границы между recomposition, local state, screen state и side effects.

---

## 18. Итог

`Watchlist Explorer` — очень сильная фича именно для изучения Compose, потому что сочетает в себе:
- реальный продуктовый смысл;
- богатую state-модель;
- список с identity и группировкой;
- эффекты и scroll;
- локальные и screen-level состояния;
- хороший материал для понимания того, что происходит в Compose "под капотом".

Главная практическая рекомендация для этого проекта:

```text
Данные остаются реактивными через текущий watchlist pipeline.
Watchlist Explorer строится как presentation feature поверх этих данных.
ViewModel владеет screen-level state.
Composable владеют local visual state.
Compose internals изучаются не на абстрактной демке, а на реальном интерактивном экране.
```

Если цель — не просто добавить ещё один экранный сценарий, а действительно разобраться в `@Composable`, recomposition, `LaunchedEffect`, `@Stable`, `@Immutable` и state ownership, эта фича подходит очень хорошо.


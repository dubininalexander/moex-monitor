# Архитектура слоя `UseCase`

## Цель документа
Этот документ фиксирует роль слоя `usecase` в проекте `MOEX Monitor`, его место в архитектуре, границы ответственности, типовые зависимости и рекомендуемый набор первых use case-классов. Документ нужен как практическая опора перед реализацией domain-слоя поверх уже существующего `SecuritiesRepository`.

---

## 1. Зачем нужен слой `usecase`

После появления:
- `MoexRemoteDataSource`;
- local data source поверх `Room`;
- `SecuritiesRepository`;

следующий логичный слой — это `usecase`, который описывает **конкретные сценарии приложения** в виде небольших целевых операций.

### Главная идея
`UseCase` должен отвечать не на вопрос:
- как сходить в БД;
- как сделать HTTP-запрос;
- как устроены DAO;

а на вопрос:
- что именно хочет сделать приложение или пользователь.

Примеры:
- добавить бумагу по `ISIN`;
- получить список сохранённых бумаг;
- обновить одну бумагу;
- обновить все бумаги;
- удалить бумагу из watchlist.

---

## 2. Место слоя `usecase` в архитектуре

Рекомендуемая цепочка зависимостей:

```text
UI -> ViewModel -> UseCase -> Repository -> DataSources -> DB / Remote API
```

### Что это означает
- `ViewModel` не должна знать деталей repository-реализации.
- `UseCase` не должен знать про `Room`, `DAO`, `ResponseBody`, `Retrofit`.
- `Repository` не должен знать про Compose state и UI-форматирование.

---

## 3. Главная ответственность `UseCase`

## 3.1. Что должен делать `UseCase`

### Описывать один конкретный сценарий
Один use case = одна осмысленная операция уровня приложения.

Примеры:
- `AddSecurityByIsinUseCase`
- `GetSavedSecuritiesUseCase`
- `GetSavedSecurityByIsinUseCase`
- `RemoveSecurityUseCase`
- `RefreshSecurityUseCase`
- `RefreshAllSecuritiesUseCase`

### Координировать вызов repository
Use case обычно:
- принимает входные параметры;
- делает минимальную orchestration-логику;
- вызывает один или несколько методов repository;
- возвращает результат вверх.

### Содержать небольшие бизнес-правила
Если правило относится к конкретному пользовательскому сценарию, его можно держать в use case.

Например:
- нормализация `ISIN` перед вызовом repository;
- решение, вызывать ли refresh сразу после добавления;
- композиция нескольких repository-операций в одном сценарии.

---

## 3.2. Чего `UseCase` делать не должен

### Не должен знать про детали хранения
Не должен работать напрямую с:
- `SavedSecurityDao`;
- `PriceSnapshotDao`;
- `AppDatabase`.

### Не должен знать про сетевые детали
Не должен использовать напрямую:
- `MoexApiInterface`;
- `ResponseBody`;
- raw mapper-ы `MOEX`.

### Не должен заниматься UI-логикой
Не должен:
- красить проценты в зелёный/красный;
- форматировать дату и цену;
- управлять Compose state.

---

## 4. Когда use case нужен, а когда можно без него

## 4.1. Когда use case точно нужен

Use case оправдан, если:
- это отдельный пользовательский сценарий;
- операция будет вызываться из `ViewModel`;
- логика должна быть тестируемой отдельно от UI;
- есть шанс, что сценарий вырастет в сложности.

Примеры из вашего проекта:
- `AddSecurityByIsinUseCase`
- `RefreshAllSecuritiesUseCase`
- `RefreshSecurityUseCase`

---

## 4.2. Когда use case можно не выделять слишком рано

Если операция пока тривиальна и используется ровно в одном месте, можно временно не плодить лишние классы.

Но для `MOEX Monitor` use case-слой уже выглядит уместным, потому что у вас есть:
- watchlist;
- refresh;
- локальная БД;
- удалённый API;
- несколько пользовательских сценариев.

---

## 5. Где располагать use case-классы

Рекомендуемая структура:

```text
app/src/main/java/com/moexmonitor/app/
└── domain/
    └── usecase/
        ├── AddSecurityByIsinUseCase.kt
        ├── GetSavedSecuritiesUseCase.kt
        ├── GetSavedSecurityByIsinUseCase.kt
        ├── RemoveSecurityUseCase.kt
        ├── RefreshSecurityUseCase.kt
        └── RefreshAllSecuritiesUseCase.kt
```

### Почему так
- слой находится в `domain`;
- use case зависит от repository interface;
- UI использует use case как точку входа в бизнес-сценарий.

---

## 6. От чего должен зависеть use case

На первом этапе use case должен зависеть только от:
- `SecurityRepository`.

Примерно так концептуально:

```text
AddSecurityByIsinUseCase(
    securityRepository,
)
```

### Почему это важно
Так вы сохраняете правильную архитектурную границу:
- `UseCase` не знает про реализацию repository;
- знает только про его контракт.

---

## 7. Какие первые use case логично сделать

## 7.1. `AddSecurityByIsinUseCase`

### Задача
Добавить бумагу в watchlist по `ISIN`.

### Что делает внутри
- принимает `isin`;
- при необходимости нормализует строку;
- вызывает `securityRepository.addSecurityByIsin(isin)`;
- возвращает `AppResult<Long>`.

### Что означает результат
- `Success(id)` — сохранённая запись создана;
- `Error(...)` — операция не удалась.

---

## 7.2. `GetSavedSecuritiesUseCase`

### Задача
Получить список всех сохранённых бумаг для watchlist.

### Что делает внутри
- вызывает `securityRepository.getSavedSecurities()`;
- возвращает `AppResult<List<SavedSecurity>>`.

### Зачем нужен
Это базовый сценарий для главного экрана.

---

## 7.3. `GetSavedSecurityByIsinUseCase`

### Задача
Получить одну сохранённую бумагу по `ISIN`.

### Что делает внутри
- принимает `isin`;
- вызывает `securityRepository.getSavedSecurityByIsin(isin)`;
- возвращает `AppResult<SavedSecurity>`.

### Зачем нужен
Подходит для detail screen или локального поиска конкретной бумаги.

---

## 7.4. `RemoveSecurityUseCase`

### Задача
Удалить бумагу из watchlist.

### Что делает внутри
- принимает `isin`;
- вызывает `securityRepository.removeSecurity(isin)`;
- возвращает `AppResult<Int>`.

### Что означает результат
Обычно `Int` — количество удалённых записей.

---

## 7.5. `RefreshSecurityUseCase`

### Задача
Обновить snapshot одной конкретной бумаги.

### Что делает внутри
- принимает `isin`;
- вызывает `securityRepository.refreshSecurity(isin)`;
- возвращает `AppResult<SavedSecurity>`.

### Зачем нужен
Нужен для:
- ручного обновления одной бумаги;
- detail screen;
- возможного pull-to-refresh отдельного элемента.

---

## 7.6. `RefreshAllSecuritiesUseCase`

### Задача
Обновить все сохранённые бумаги.

### Что делает внутри
- вызывает `securityRepository.refreshAllSecurities()`;
- возвращает aggregated result.

### Текущий контракт
Сейчас у вас repository возвращает:

```text
AppResult<List<AppResult<SavedSecurity>>>
```

Это означает:
- outer result — удалось ли вообще выполнить bulk-операцию;
- inner results — результат refresh для каждой бумаги.

---

## 8. Рекомендуемые сигнатуры use case

Ниже не реализация, а рекомендуемые контракты.

### `AddSecurityByIsinUseCase`
```text
suspend operator fun invoke(isin: String): AppResult<Long>
```

### `GetSavedSecuritiesUseCase`
```text
suspend operator fun invoke(): AppResult<List<SavedSecurity>>
```

### `GetSavedSecurityByIsinUseCase`
```text
suspend operator fun invoke(isin: String): AppResult<SavedSecurity>
```

### `RemoveSecurityUseCase`
```text
suspend operator fun invoke(isin: String): AppResult<Int>
```

### `RefreshSecurityUseCase`
```text
suspend operator fun invoke(isin: String): AppResult<SavedSecurity>
```

### `RefreshAllSecuritiesUseCase`
```text
suspend operator fun invoke(): AppResult<List<AppResult<SavedSecurity>>>
```

---

## 9. Нужно ли use case что-то маппить

### Обычно нет, если repository уже вернул domain model
Если repository возвращает:
- `SavedSecurity`
- `AppResult<...>`

то use case может быть тонким.

### Иногда да
Если use case агрегирует несколько сценариев или объединяет несколько repository-вызовов, у него может появиться собственная orchestration-логика.

Но в вашем текущем проекте use case пока может быть очень тонким.

---

## 10. Что возвращать из use case

На первом этапе можно спокойно пробрасывать наружу уже существующий `AppResult`.

### Это нормально, если:
- у вас ещё нет отдельной доменной error-модели;
- проект в стадии активного формирования архитектуры.

Позже, если захотите, можно выделить отдельные domain-result типы.

---

## 11. Как use case будет использоваться в `ViewModel`

Примерно так:

```text
MainViewModel(
    addSecurityByIsinUseCase,
    getSavedSecuritiesUseCase,
    refreshAllSecuritiesUseCase,
    removeSecurityUseCase,
)
```

### Роль ViewModel
`ViewModel` должна:
- запускать coroutine;
- вызывать use case;
- переводить результат в UI state.

### Роль UseCase
`UseCase` должен:
- выразить сценарий приложения;
- спрятать детали orchestration;
- сделать вызов repository единообразным.

---

## 12. Threading responsibility

### Кто запускает coroutine
Обычно:
- `ViewModel`
- или временно `Activity`, если это тестовый код.

### Кто отвечает за IO
Если `Repository` и `DataSource` уже правильно работают с `Dispatchers.IO`, use case может оставаться тонким и не вмешиваться в threading policy.

### Практический вывод
На вашем текущем этапе use case не обязан сам переключать dispatcher, если это уже корректно делают нижние слои.

---

## 13. Порядок реализации use case-слоя

### Шаг 1
Создать папку:

```text
domain/usecase/
```

### Шаг 2
Создать первые классы:
- `AddSecurityByIsinUseCase`
- `GetSavedSecuritiesUseCase`
- `GetSavedSecurityByIsinUseCase`
- `RemoveSecurityUseCase`
- `RefreshSecurityUseCase`
- `RefreshAllSecuritiesUseCase`

### Шаг 3
Сделать тонкие обёртки над `SecurityRepository`.

### Шаг 4
Подключить use case в `ViewModel` или временно в тестовый harness.

---

## 14. Что пока не нужно делать в use case-слое

Пока не стоит:
- строить отдельную сложную иерархию `BaseUseCase`;
- заводить по 5 внутренних helper-классов для каждого use case;
- смешивать в use case `MOEX` raw models;
- тянуть туда `DAO`, `Room`, `Retrofit`.

Use case должен оставаться простым слоем бизнес-сценариев.

---

## 15. Минимально достаточный стартовый набор

Если делать только самое нужное, я бы начал с:
- `AddSecurityByIsinUseCase`
- `GetSavedSecuritiesUseCase`
- `RefreshAllSecuritiesUseCase`
- `RemoveSecurityUseCase`

Этого уже достаточно, чтобы собрать первый watchlist flow.

---

## 16. Итог

Слой `usecase` в `MOEX Monitor` нужен для того, чтобы:
- отделить пользовательские сценарии от деталей repository;
- упростить `ViewModel`;
- сделать бизнес-операции явными и тестируемыми;
- подготовить проект к росту без перегрузки UI и data-слоёв.

Главный смысл use case-слоя:
- один класс = один понятный сценарий приложения.


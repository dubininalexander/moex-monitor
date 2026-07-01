# Архитектура слоя `UseCase`

Документ фиксирует **текущий** use case-слой проекта `MOEX Monitor`. В коде слой уже реализован и располагается в `app/src/main/java/com/moexmonitor/app/domain/usecase/`.

---

## 1. Роль use case-слоя в текущем проекте

Use case-слой нужен как тонкая прослойка между `ViewModel` и репозиториями/интеграциями.

Текущая цепочка зависимостей:

```text
UI -> ViewModel -> UseCase -> Repository -> DataSource -> Room / Retrofit
```

В проекте use case-слой решает три задачи:
- делает пользовательские сценарии явными;
- не даёт `ViewModel` зависеть от repository API напрямую;
- оставляет место для сценарной логики, если она нужна.

---

## 2. Где лежат use case-классы

Папка:

```text
app/src/main/java/com/moexmonitor/app/domain/usecase/
```

Актуальный набор файлов:
- `AddSecurityByIsinUseCase.kt`
- `GetSavedSecuritiesUseCase.kt`
- `GetSavedSecurityByIsinUseCase.kt`
- `GetSecurityPriceChartUseCase.kt`
- `ObserveSavedSecuritiesUseCase.kt`
- `RefreshAllSecuritiesUseCase.kt`
- `RefreshSecurityUseCase.kt`
- `RemoveSecurityUseCase.kt`
- `RequestAiAnalysisUseCase.kt`
- `SmartRefreshSecuritiesUseCases.kt`

---

## 3. Типы use case-ов, которые уже есть

### 3.1 CRUD / watchlist use case-ы
- `AddSecurityByIsinUseCase`
- `GetSavedSecuritiesUseCase`
- `GetSavedSecurityByIsinUseCase`
- `RemoveSecurityUseCase`

### 3.2 Refresh / market data use case-ы
- `ObserveSavedSecuritiesUseCase`
- `RefreshSecurityUseCase`
- `RefreshAllSecuritiesUseCase`
- `GetSecurityPriceChartUseCase`

### 3.3 Integration / orchestration use case-ы
- `RequestAiAnalysisUseCase`
- `SmartRefreshSecuritiesUseCases`

Это уже показывает важную особенность проекта: use case-слой не ограничивается только CRUD-сценариями, а покрывает также chart loading, AI и конкурентное orchestration-обновление.

---

## 4. Текущие зависимости use case-слоя

### Через `SecurityRepository`
На `SecurityRepository` опираются:
- `AddSecurityByIsinUseCase`
- `GetSavedSecuritiesUseCase`
- `GetSavedSecurityByIsinUseCase`
- `GetSecurityPriceChartUseCase`
- `ObserveSavedSecuritiesUseCase`
- `RefreshAllSecuritiesUseCase`
- `RefreshSecurityUseCase`
- `RemoveSecurityUseCase`
- `SmartRefreshSecuritiesUseCases`

### Через `GigaChatRepository`
На `GigaChatRepository` опирается:
- `RequestAiAnalysisUseCase`

---

## 5. Большинство use case-ов сейчас тонкие

В текущем проекте значительная часть use case-классов — это очень тонкие обёртки над repository API.

Например:
- `AddSecurityByIsinUseCase` просто делегирует в `securityRepository.addSecurityByIsin(isin)`;
- `GetSavedSecuritiesUseCase` делегирует в `securityRepository.getSavedSecurities()`;
- `ObserveSavedSecuritiesUseCase` делегирует `Flow` наблюдения;
- `RefreshSecurityUseCase` делегирует `refreshSecurity(isin)`.

Это нормальное состояние для текущей стадии проекта:
- сценарии уже явно названы;
- `ViewModel` зависят от use case, а не от repository;
- сложность можно наращивать позже без ломки UI-слоя.

---

## 6. Use case-ы и их реальные сигнатуры

### `AddSecurityByIsinUseCase`

```text
suspend operator fun invoke(isin: String): AppResult<Long>
```

Назначение:
- добавить бумагу по `ISIN`;
- вернуть id созданной записи.

### `GetSavedSecuritiesUseCase`

```text
suspend operator fun invoke(): AppResult<List<SavedSecurity>>
```

Назначение:
- разово получить список всех сохранённых бумаг.

### `ObserveSavedSecuritiesUseCase`

```text
operator fun invoke(): Flow<List<SavedSecurity>>
```

Назначение:
- реактивно наблюдать watchlist;
- использовать `Room Flow` как источник истины для главного экрана.

Это важное отличие от старых версий документации: watchlist уже переведён на реактивную модель.

### `GetSavedSecurityByIsinUseCase`

```text
suspend operator fun invoke(isin: String): AppResult<SavedSecurity>
```

Назначение:
- получить одну бумагу для detail screen.

### `RemoveSecurityUseCase`

```text
suspend operator fun invoke(isin: String): AppResult<Int>
```

Назначение:
- удалить бумагу из watchlist;
- вернуть количество удалённых строк.

### `RefreshSecurityUseCase`

```text
suspend operator fun invoke(isin: String): AppResult<SavedSecurity>
```

Назначение:
- обновить одну бумагу по уже сохранённым локальным идентификаторам.

### `RefreshAllSecuritiesUseCase`

```text
suspend operator fun invoke(): AppResult<List<AppResult<SavedSecurity>>>
```

Назначение:
- выполнить простой bulk refresh всех бумаг.

Важно:
- это не smart refresh session-model;
- это тонкая обёртка над `SecurityRepository.refreshAllSecurities()`.

### `GetSecurityPriceChartUseCase`

```text
suspend operator fun invoke(
    security: SavedSecurity,
    days: Int = 30,
): AppResult<List<PriceCandle>>
```

Назначение:
- загрузить свечи для detail screen.

### `RequestAiAnalysisUseCase`

```text
suspend operator fun invoke(security: SavedSecurity): AppResult<AiAnalysisResult>
```

Назначение:
- собрать prompt по данным бумаги;
- запросить ответ у `GigaChatRepository`;
- превратить результат в `AiAnalysisResult`.

### `SmartRefreshSecuritiesUseCases`

```text
operator fun invoke(): Flow<SmartRefreshSessionStatus>
```

Назначение:
- orchestrate параллельный refresh всего watchlist;
- отдавать промежуточные и финальные статусы сессии.

---

## 7. Какие use case-ы содержат заметную бизнес-логику

### `RequestAiAnalysisUseCase`
Это один из немногих нетривиальных use case-ов.

Он:
- строит текстовый prompt;
- учитывает тип инструмента через `SavedSecurityType`;
- валидирует ответ модели;
- возвращает уже доменный `AiAnalysisResult`.

### `SmartRefreshSecuritiesUseCases`
Это второй действительно насыщенный use case.

Он:
- получает список бумаг;
- параллелит `refreshSecurity(...)`;
- агрегирует прогресс;
- формирует статусы `Started / InProgress / Finished / Failed`.

Остальные use case-ы пока намеренно остаются простыми.

---

## 8. Почему это нормальная архитектура для текущего проекта

Не каждый use case обязан быть сложным.

Для `MOEX Monitor` текущий баланс выглядит правильным:
- простые CRUD-сценарии выражены как явные классы;
- более сложные сценарии (`AI`, `smart refresh`) уже имеют отдельное место в domain-слое;
- `ViewModel` не разрастаются за счёт прямой работы с repository.

Это лучше, чем:
- тащить весь repository API прямо в `ViewModel`;
- или, наоборот, искусственно усложнять каждый use case лишними уровнями абстракции.

---

## 9. Как use case-ы используются в UI

### `WatchlistViewModel`
Использует:
- `ObserveSavedSecuritiesUseCase`
- `RemoveSecurityUseCase`
- `SmartRefreshSecuritiesUseCases`

### `AddScreenViewModel`
Использует:
- `AddSecurityByIsinUseCase`

### `SecurityDetailsViewModel`
Использует:
- `GetSavedSecurityByIsinUseCase`
- `GetSecurityPriceChartUseCase`
- `RefreshSecurityUseCase`
- `RequestAiAnalysisUseCase`

То есть use case-слой уже является основным входом в бизнес-сценарии для всех реальных экранов.

---

## 10. Как use case-слой создаётся через Hilt

Все use case-классы создаются через constructor injection:
- отдельного `UseCaseModule` в проекте сейчас нет;
- зависимости простые и не требуют `@Provides`/`@Binds`;
- Hilt автоматически поднимает use case, если доступны их repository-зависимости.

Это соответствует текущей простоте слоя и не требует лишней DI-инфраструктуры.

---

## 11. Что use case-слой не должен делать

Даже с учётом текущего состояния, use case-ы не должны:
- напрямую работать с `DAO`;
- напрямую работать с `Retrofit API`;
- управлять `NavController`;
- строить Compose state;
- заниматься UI-форматированием.

Эти границы в проекте сейчас в целом соблюдаются.

---

## 12. Что изменилось по сравнению со старыми планами

### Раньше предполагалось
- что watchlist сначала будет read-on-demand;
- что use case-слой только готовится;
- что многие экраны ещё не существуют.

### Сейчас по факту
- watchlist уже работает через `ObserveSavedSecuritiesUseCase` и `Flow`;
- detail screen уже использует chart + AI use case-ы;
- smart refresh уже реализован как отдельный orchestration use case.

Именно эти факты должны считаться базовой архитектурной реальностью проекта.

---

## 13. Итог

Use case-слой `MOEX Monitor` уже выполняет свою основную роль:
- изолирует `ViewModel` от repository API;
- делает сценарии приложения явными;
- оставляет пространство для сложной orchestration-логики там, где она действительно нужна.

Текущая практическая формула слоя такая:

```text
Простые сценарии = тонкие use case-обёртки.
Сложные сценарии = отдельные use case с собственной логикой.
```

Для текущего кода это означает:
- CRUD и чтение списка оформлены явно;
- chart и AI вынесены из `ViewModel`;
- smart refresh живёт в domain/usecase, а не в UI и не в repository.

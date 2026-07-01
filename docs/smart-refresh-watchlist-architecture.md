# Архитектура `Smart Refresh Watchlist`

Документ описывает **текущую реализацию** smart refresh для watchlist. Старые версии документа описывали планируемую feature со множеством вариантов UX и coroutine-экспериментов. В коде уже есть рабочая реализация, и ниже зафиксировано именно её фактическое устройство.

---

## 1. Где реализована feature

### Use case
Файл: `app/src/main/java/com/moexmonitor/app/domain/usecase/SmartRefreshSecuritiesUseCases.kt`

### ViewModel-интеграция
Файл: `app/src/main/java/com/moexmonitor/app/ui/screen/watchlist/WatchlistViewModel.kt`

### UI-отображение статуса
Файлы:
- `ui/screen/watchlist/WathlistStatusMessage.kt`
- `ui/screen/watchlist/WatchlistTopBar.kt`
- `ui/screen/watchlist/WatchlistScreenContent.kt`

---

## 2. Архитектурная идея текущей реализации

Smart refresh реализован как **отдельный orchestration-use case**, а не как часть `SecurityRepository`.

Текущая цепочка:

```text
WatchlistScreen
    -> WatchlistViewModel
        -> SmartRefreshSecuritiesUseCases
            -> SecurityRepository.getSavedSecurities()
            -> SecurityRepository.refreshSecurity(isin)
```

При этом сам список бумаг продолжает жить по реактивному pipeline:

```text
Room Flow
    -> SecurityRepository.observeSavedSecurities()
    -> ObserveSavedSecuritiesUseCase
    -> WatchlistViewModel
    -> WatchlistUiState.items
```

Это важное разделение ответственности:
- **данные списка** приходят из `Room Flow`;
- **состояние процесса обновления** приходит из отдельного smart refresh use case.

---

## 3. Почему smart refresh вынесен в отдельный use case

`SecurityRepository` умеет обновлять одну бумагу: `refreshSecurity(isin)`.

Но smart refresh добавляет отдельную логику уровня сценария:
- получить список бумаг;
- запустить обновление многих бумаг;
- выполнять обновления параллельно;
- собирать прогресс;
- сообщать промежуточные и финальные статусы.

Эта ответственность логически относится к use case-слою, а не к repository.

---

## 4. Текущий контракт smart refresh

### 4.1 Use case

`SmartRefreshSecuritiesUseCases` имеет оператор:

```text
operator fun invoke(): Flow<SmartRefreshSessionStatus>
```

### 4.2 Статусы

В коде используется sealed interface `SmartRefreshSessionStatus`:
- `Started(totalCount)`
- `InProgress(totalCount, completedCount, failedCount, successCount)`
- `Finished(totalCount, failedCount, successCount)`
- `Failed(message)`

Это и есть реальный контракт между use case и `WatchlistViewModel`.

### 4.3 Чего в текущем контракте нет

По сравнению со старым планом в коде **нет**:
- `ItemStarted` / `ItemSucceeded` / `ItemFailed` событий как отдельных сущностей;
- отдельного `Cancelled` статуса в потоке;
- `SmartRefreshSummary` модели;
- per-item `refreshingIsins` и `failedRefreshIsins` в `UiState`.

То есть текущая версия делает ставку на агрегированный session progress, а не на детальный item-level event stream.

---

## 5. Алгоритм работы `SmartRefreshSecuritiesUseCases`

### Шаг 1. Получить список бумаг
Use case вызывает:

```text
securityRepository.getSavedSecurities()
```

Если список получить не удалось, наружу отправляется:
- `SmartRefreshSessionStatus.Failed(...)`

### Шаг 2. Отправить `Started`
Если список получен успешно:
- считается `totalCount`;
- эмитится `Started(totalCount)`.

### Шаг 3. Подготовить сбор прогресса
Use case создаёт:
- `Channel<Boolean>` для передачи результатов отдельных обновлений;
- отдельную coroutine `progressConsumer`, которая:
  - увеличивает `successCount` или `failedCount`;
  - увеличивает `completedCount`;
  - эмитит `InProgress(...)`;
  - после закрытия канала эмитит `Finished(...)`.

### Шаг 4. Запустить refresh по всем элементам
Для каждой бумаги создаётся `async`-задача, которая вызывает:

```text
securityRepository.refreshSecurity(item.isin)
```

Результат конвертируется в `Boolean`:
- `true` — успех;
- `false` — ошибка.

### Шаг 5. Дождаться завершения всех задач
Use case вызывает:

```text
awaitAll()
```

### Шаг 6. Закрыть прогресс-канал и завершить session
После `awaitAll()`:
- `progressChannel.close()`;
- `progressConsumer.join()`.

Это приводит к финальному `Finished(...)`.

---

## 6. Текущая coroutine-модель

### Основа
Внутри use case используется:

```text
channelFlow + supervisorScope + async + awaitAll
```

### Что это даёт
- use case отдаёт поток статусов наружу;
- обновления запускаются параллельно;
- одна ошибка отдельной бумаги не валит остальные обновления;
- progress агрегируется по мере прихода результатов.

### Почему именно `supervisorScope`
Это соответствует текущему product-поведению:
- одна бумага может не обновиться;
- остальные продолжают обновляться;
- итоговая сессия может завершиться частичным успехом.

### Что происходит с исключениями
Внутри item-task:
- `CancellationException` пробрасывается дальше;
- обычные `Throwable` ловятся, превращаются в `AppResult.Error` и засчитываются как `false` в progress.

Это означает:
- user/system cancellation сохраняет корректную coroutine-cancellation семантику;
- обычные ошибки не рушат всю сессию.

---

## 7. Интеграция в `WatchlistViewModel`

### Зависимости ViewModel
`WatchlistViewModel` сейчас получает:
- `ObserveSavedSecuritiesUseCase`
- `RemoveSecurityUseCase`
- `SmartRefreshSecuritiesUseCases`

### Внутреннее состояние
Для smart refresh у `WatchlistViewModel` есть:
- `smartRefreshJob: Job?`
- `smartRefreshStatusHideJob: Job?`

### Поведение по кнопке
Action:
- `WatchlistUiAction.SmartRefreshClicked`

Текущая UX-модель такая:
- если smart refresh **не идёт** — стартуем новую сессию;
- если smart refresh **уже идёт** — повторное нажатие отменяет текущую сессию.

То есть реализована модель **toggle start/cancel**, а не отдельная кнопка `Cancel` в контракте `UiAction`.

### Как ViewModel обрабатывает статусы
- `Started` -> показывает текст `"Запуск..."`
- `InProgress` -> показывает `"В процессе: X/Y"`
- `Finished` -> показывает `"Обновление завершено"` или `"Завершено с ошибками: F/T"`
- `Failed` -> пишет ошибку в state и эмитит snackbar

### Автоскрытие статуса
После финальных состояний ViewModel запускает `smartRefreshStatusHideJob`, который через 3 секунды очищает `smartRefreshSessionState`, если активная сессия уже не в `Started/InProgress`.

---

## 8. Отображение smart refresh в UI

### `WatchlistUiState`
Файл: `ui/screen/watchlist/WatchlistUiState.kt`

Для smart refresh в state используются поля:
- `smartRefreshSessionState.smartRefreshSessionStatus`
- `smartRefreshSessionState.smartRefreshStatusMessage`

### `WatchlistStatusMessage`
Файл: `ui/screen/watchlist/WathlistStatusMessage.kt`

Показывает карточку статуса, если есть `smartRefreshStatusMessage`.

Внутри:
- заголовок `Умное обновление`;
- текстовый статус;
- процент прогресса для `InProgress`.

### `WatchlistTopBar`
Получает `smartRefreshSessionStatus` и может менять состояние refresh-кнопки/элементов верхней панели в зависимости от активности сессии.

### Источник истины для списка остаётся прежним
Smart refresh **не подменяет** список вручную. Элементы экрана обновляются автоматически через `observeSavedSecurities()` после изменений в БД.

---

## 9. Что именно уже реализовано

### Реализовано
- отдельный smart refresh use case;
- потоковый контракт `Flow<SmartRefreshSessionStatus>`;
- параллельное обновление через `async`;
- изоляция item-level ошибок через `supervisorScope`;
- агрегированный progress;
- отмена активной сессии повторным нажатием;
- auto-hide статусного сообщения;
- snackbar для ошибочных сценариев;
- реактивное обновление списка из базы по мере refresh.

### Пока не реализовано
- отдельный `CancelSmartRefreshClicked` action;
- `Cancelled` статус в event stream;
- retry failed items only;
- stale-only policy;
- item-level progress sets (`refreshingIsins`, `failedRefreshIsins`);
- сохранение состояния refresh между пересозданиями процесса;
- фоновый refresh вне жизненного цикла `WatchlistViewModel`.

---

## 10. Как соотносится smart refresh и обычный refresh

В проекте есть два уровня API:

### Базовый bulk refresh
`SecurityRepository.refreshAllSecurities()`
- простой сценарий;
- последовательный проход по списку;
- без progress session-модели.

### Smart refresh
`SmartRefreshSecuritiesUseCases`
- screen-level orchestration;
- параллельное выполнение;
- промежуточные статусы;
- интеграция с `WatchlistViewModel`.

Практически главным рабочим путём для watchlist сейчас является именно smart refresh.

---

## 11. Архитектурные выводы

Текущая реализация smart refresh строится по формуле:

```text
Repository refreshes one item.
UseCase orchestrates many items.
ViewModel owns the session lifecycle.
UI shows aggregated progress.
Room Flow keeps the list up to date.
```

Это даёт следующие свойства:
- данные watchlist остаются реактивными;
- конкурентная логика не смешивается с repository;
- частичные ошибки не ломают всю сессию;
- cancellation работает через обычную coroutine-модель.

---

## 12. Итог

`Smart Refresh Watchlist` в текущем коде — это уже реализованная session-like feature, но в компактной форме:
- use case возвращает агрегированные статусы;
- `WatchlistViewModel` управляет `Job` и UI-сообщениями;
- каждая бумага обновляется через существующий `SecurityRepository.refreshSecurity(isin)`;
- список экрана остаётся привязанным к `Room Flow`.

Именно эта схема соответствует текущему состоянию `MOEX Monitor`.

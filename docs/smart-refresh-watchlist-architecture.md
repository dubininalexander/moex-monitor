# Архитектура `Smart Refresh Watchlist`

## Цель документа
Этот документ описывает архитектуру фичи `Smart Refresh Watchlist` для проекта `MOEX Monitor`.

Фича нужна не только как полезный продуктовый сценарий для watchlist, но и как **практический учебный полигон для глубокого освоения Kotlin Coroutines**:
- `launch`
- `async`
- `coroutineScope`
- `supervisorScope`
- propagation исключений
- cancellation

Документ фиксирует:
- продуктовую идею фичи;
- почему она хорошо подходит для изучения coroutines;
- пользовательские сценарии;
- рекомендуемую архитектуру по слоям;
- модель состояния и эффектов;
- рекомендуемую стратегию concurrency;
- ошибки, отмену и lifecycle-поведение;
- пошаговый план реализации и тестирования.

Код в документе не является реализацией. Это архитектурная спецификация и roadmap для ручной разработки.

---

## 1. Что такое `Smart Refresh Watchlist`

`Smart Refresh Watchlist` — это расширенный сценарий обновления списка бумаг, который:
- обновляет не просто «всё подряд»;
- умеет показывать прогресс по элементам;
- допускает частичные успехи и частичные ошибки;
- умеет отменяться;
- корректно переживает уход со screen;
- предотвращает хаотичные параллельные refresh-запуски;
- становится понятной демонстрацией structured concurrency.

### Простая формулировка
Пользователь открывает watchlist и запускает smart refresh.

Система:
1. берёт текущий список бумаг;
2. решает, что именно нужно обновить;
3. обновляет бумаги конкурентно;
4. показывает прогресс и частичные результаты;
5. корректно обрабатывает ошибки отдельных элементов;
6. поддерживает отмену.

---

## 2. Почему именно эта фича хорошо подходит для изучения `Coroutines`

Если цель — дойти до **очень твёрдого уровня** по coroutine-мышлению, то фича должна заставить пройти через несколько реально разных режимов конкурентного исполнения.

`Smart Refresh Watchlist` подходит идеально, потому что в ней естественно возникают все ключевые вопросы.

### 2.1 `launch`
Нужен для:
- запуска refresh-сценария из `ViewModel`;
- запуска фонового orchestration job;
- отмены предыдущего refresh перед новым.

### 2.2 `async`
Нужен для:
- параллельного обновления нескольких бумаг;
- сбора результатов по каждой бумаге;
- осознанного выбора между `awaitAll()` и поштучным `await()`.

### 2.3 `coroutineScope`
Нужен, чтобы понять fail-fast модель:
- если один дочерний coroutine падает,
- как это влияет на весь refresh-сценарий;
- когда это желаемое поведение, а когда нет.

### 2.4 `supervisorScope`
Нужен, чтобы реализовать более «живой» продуктовый сценарий:
- одна бумага не обновилась;
- остальные всё равно продолжают обновляться.

Это почти идеальный учебный кейс для разницы между:
- «одна ошибка валит всё»;
- «ошибки изолированы по элементам».

### 2.5 Exception propagation
Фича вынуждает понять:
- где исключение превращать в `AppResult.Error`;
- где его надо пробрасывать;
- как ведут себя `launch` и `async` при ошибках;
- что именно делает `await()` с исключениями.

### 2.6 Cancellation
Фича естественно требует:
- отменять refresh при уходе со screen;
- отменять старый refresh при старте нового;
- поддерживать кнопку `Cancel`;
- понимать cooperative cancellation.

То есть это не искусственная учебная задача, а реальный UX-сценарий, в котором coroutines раскрываются полностью.

---

## 3. Зачем фича нужна продуктово

Даже без учебной цели `Smart Refresh Watchlist` полезен сам по себе.

### Польза для пользователя
- пользователь видит, что именно сейчас обновляется;
- при медленном интернете прогресс не выглядит «замороженным»;
- если одна бумага не обновилась, остальные не теряются;
- можно прервать долгую операцию;
- можно видеть, какие бумаги stale, а какие уже актуальны.

### Польза для проекта
Фича подготавливает проект к следующим возможностям:
- автообновление по таймеру;
- refresh только stale элементов;
- refresh только visible элементов;
- per-item refresh;
- retry failed items;
- более сложная стратегия сетевой нагрузки.

---

## 4. Главная идея smart refresh

Рекомендуемая первая архитектурная версия:

```text
Smart Refresh = session-based orchestrated refresh
```

То есть refresh рассматривается как отдельная **сессия** со своим жизненным циклом:
- started
- in progress
- partially failed / completed
- cancelled

### Почему это лучше обычного флага `isRefreshing`
Один `Boolean` быстро перестаёт быть достаточным, когда появляются:
- прогресс;
- частичные ошибки;
- cancellation;
- retry;
- item-level status.

Поэтому фичу лучше проектировать не как:
- «есть refresh / нет refresh»

а как:
- «идёт конкретная refresh-сессия с прогрессом и результатом».

---

## 5. Место фичи в текущей архитектуре

Рекомендуемая цепочка:

```text
WatchlistScreen
    -> WatchlistViewModel
        -> SmartRefreshWatchlistUseCase
            -> SecurityRepository.refreshSecurity(isin)
```

При этом текущее reactive-наблюдение списка остаётся:

```text
Room Flow -> Repository.observeSavedSecurities() -> ObserveSavedSecuritiesUseCase -> WatchlistViewModel -> UiState
```

### Важная идея
`SmartRefreshWatchlistUseCase` не должен возвращать готовый «новый список для UI».

Он должен отвечать за:
- orchestration refresh-сессии;
- конкурентный запуск per-item update;
- агрегацию статусов и summary.

А реальный список бумаг по-прежнему приходит реактивно из базы через `observeSavedSecurities()`.

### Почему это правильно
Так мы разделяем:
- **истину данных** — через БД и `Flow`;
- **истину процесса refresh** — через отдельное session/progress состояние.

---

## 6. Почему не стоит просто усложнять текущий `RefreshAllSecuritiesUseCase`

Текущий `RefreshAllSecuritiesUseCase` в проекте концептуально ближе к простому сценарию:
- взять все бумаги;
- по одной обновить;
- вернуть список результатов.

Для `Smart Refresh Watchlist` этого уже мало.

### Новые требования
Фича должна уметь:
- запускаться как отдельная session;
- работать параллельно;
- изолировать ошибки отдельных элементов;
- сообщать прогресс во время выполнения;
- отменяться;
- различать completed / cancelled / partial success.

### Практический вывод
Лучше выделить **новый use case**, например:

```text
SmartRefreshWatchlistUseCase
```

А старый `RefreshAllSecuritiesUseCase` можно оставить:
- как простой сценарий;
- как legacy-путь;
- либо позже сделать thin-wrapper поверх нового механизма.

---

## 7. Основные продуктовые сценарии пользователя

Ниже — рекомендуемые пользовательские сценарии, которые должны быть зафиксированы заранее.

---

## 7.1 Сценарий: ручной smart refresh всего списка

### Что делает пользователь
Пользователь открывает watchlist и нажимает `Smart Refresh`.

### Что ожидает
- начинается обновление;
- экран не блокируется полностью;
- виден прогресс;
- элементы постепенно становятся актуальными.

### Что делает система
1. создаёт refresh-session;
2. помечает UI как `smartRefreshInProgress = true`;
3. определяет список бумаг для обновления;
4. запускает per-item refresh конкурентно;
5. обновляет progress;
6. завершает session summary;
7. показывает snackbar с итогом.

### UX-результат
- `12/15 updated`
- `3 failed`
- список при этом продолжает быть видимым.

---

## 7.2 Сценарий: часть бумаг обновилась, часть нет

### Что делает пользователь
Нажал refresh и ждёт результат.

### Что может произойти
- 10 бумаг обновились успешно;
- 2 вернули сетевую ошибку;
- 1 бумага временно недоступна по API.

### Ожидаемое поведение
- уже успешные обновления не откатываются;
- refresh всей сессии не считается тотально проваленным;
- пользователь видит итог типа:
  - `Updated 10 of 13`
  - `3 items failed`

### Архитектурный смысл
Это главный аргумент в пользу `supervisorScope` на уровне per-item refresh.

---

## 7.3 Сценарий: пользователь запускает refresh повторно, пока старый ещё идёт

### Что делает пользователь
Нажимает `Smart Refresh` второй раз во время текущего обновления.

### Рекомендуемое поведение
Есть 2 допустимые UX-модели:

#### Вариант A — блокировка повторного запуска
- кнопка disabled, пока идёт refresh.

#### Вариант B — restart latest
- новый запуск отменяет старую сессию;
- стартует новая.

### Рекомендация для учебной цели
Лучше выбрать **restart latest**.

### Почему
Это даёт реальную практику:
- хранение `Job`;
- `cancel()`;
- ожидание завершения старого job;
- старт нового orchestration.

---

## 7.4 Сценарий: пользователь уходит с watchlist screen во время refresh

### Что делает пользователь
Открыл `AddSecurity` или details screen, либо вообще покинул экран.

### Ожидаемое поведение для первой версии
Refresh должен отмениться вместе с `WatchlistViewModel`.

### Почему
Это самый чистый и понятный lifecycle-сценарий:
- job живёт в `viewModelScope`;
- `ViewModel` cleared -> refresh cancelled.

### Что это даёт для обучения
Это прямой практический кейс на:
- structured concurrency;
- lifecycle cancellation;
- cooperative cancellation.

---

## 7.5 Сценарий: пользователь нажимает `Cancel`

### Что делает пользователь
Понимает, что refresh идёт долго, и хочет его остановить.

### Ожидаемое поведение
- активная refresh-session отменяется;
- уже сохранённые успешные результаты остаются;
- оставшиеся задачи не продолжаются;
- UI выходит из режима progress;
- показывается `Refresh cancelled`.

### Архитектурный смысл
Это важный кейс для явной пользовательской cancellation, а не только lifecycle-cancellation.

---

## 7.6 Сценарий: refresh запускается, когда список пуст

### Что делает пользователь
Нажимает refresh на пустом watchlist.

### Ожидаемое поведение
- тяжёлая refresh-session не запускается;
- пользователь видит сообщение:
  - `Watchlist is empty`
  - или `Nothing to refresh`

### Почему это важно
Не всякая coroutine-задача должна запускаться просто потому, что можно.
Нужны входные guard-условия.

---

## 7.7 Сценарий: одна бумага очень медленная

### Что происходит
Один инструмент отвечает заметно дольше остальных.

### Ожидаемое поведение
- другие инструменты не ждут его в UI-смысле;
- прогресс обновляется по мере завершения задач;
- экран не выглядит зависшим.

### Практический смысл
Это полезный кейс на:
- конкурентное выполнение;
- частичные промежуточные состояния;
- постепенное обновление прогресса.

---

## 7.8 Сценарий: пользователь удаляет бумагу, пока идёт refresh

### Что делает пользователь
Во время активного refresh удаляет item через `swipe-to-delete`.

### Рекомендуемое поведение первой версии
Самый простой и безопасный вариант:
- во время smart refresh временно disable destructive list actions;
- либо delete action доступен, но item помечается как skipped/ignored для текущей session.

### Рекомендация
Для первой реализации проще:
- **не смешивать reorder/delete с smart refresh одновременно**;
- на время активной session ограничить конфликтующие действия.

---

## 8. Учебные цели фичи по coroutine-темам

Это важный раздел: фича должна быть не просто реализована, а осознанно использоваться для обучения.

### 8.1 Что нужно понять через `launch`
Нужно прочувствовать, что `launch` подходит для:
- fire-and-manage сценариев;
- jobs, которыми управляет `ViewModel`;
- отменяемых процессов без немедленного возврата результата.

### 8.2 Что нужно понять через `async`
Нужно увидеть, что `async` нужен не «вместо launch вообще», а там, где есть:
- дочерняя конкурентная работа;
- ожидаемый результат;
- сбор результатов в конце.

### 8.3 Что нужно понять через `coroutineScope`
Нужно руками увидеть fail-fast модель:
- один child падает;
- parent scope падает;
- siblings отменяются.

### 8.4 Что нужно понять через `supervisorScope`
Нужно увидеть обратное:
- один child падает;
- siblings продолжают жить;
- parent scope остаётся жив.

### 8.5 Что нужно понять через exception propagation
Нужно отдельно разобрать:
- где ошибка как `Throwable`;
- где ошибка как `AppResult.Error`;
- что будет, если внутри `async` бросить исключение;
- когда оно материализуется — в момент старта или в `await()`.

### 8.6 Что нужно понять через cancellation
Нужно отработать:
- user-driven cancellation;
- lifecycle cancellation;
- cancellation предыдущего refresh перед новым;
- почему child coroutines тоже отменяются.

---

## 9. Рекомендуемая модель ответственности по слоям

---

## 9.1 UI / Screen
`WatchlistScreen` или `WatchlistScreenContent` должны отвечать за:
- кнопку `Smart Refresh`;
- кнопку `Cancel`;
- визуальный прогресс;
- item-level индикаторы обновления;
- блокировку конфликтующих действий, если принято такое UX-решение.

### UI не должен
- сам запускать coroutine orchestration;
- решать, когда use case параллелить;
- знать про `supervisorScope`/`async` детали.

---

## 9.2 `WatchlistViewModel`
`WatchlistViewModel` должна быть владельцем refresh-session на уровне экрана.

### Что делает `ViewModel`
- принимает `UiAction.StartSmartRefresh`;
- решает, можно ли стартовать session;
- хранит активный `Job` refresh-процесса;
- запускает use case в `viewModelScope`;
- принимает промежуточные progress updates;
- обновляет `UiState`;
- эмитит итоговые `UiEffect`.

### Что не должна делать
- содержать сетевую логику;
- напрямую работать с DAO/Retrofit;
- сама решать, как именно параллелить per-item refresh.

---

## 9.3 `SmartRefreshWatchlistUseCase`
Это центральная точка orchestration для feature.

### Его ответственность
- принять список бумаг или их `isin`;
- применить refresh policy;
- конкурентно запустить per-item refresh;
- отдавать промежуточные progress events;
- собрать финальный summary;
- быть явным местом для `coroutineScope` / `supervisorScope`-логики.

### Почему это место лучше всего
Потому что это именно сценарий уровня приложения:
- не UI-логика;
- не repository-деталь;
- а orchestration конкретной продуктовой операции.

---

## 9.4 `SecurityRepository`
Repository должен оставаться относительно простым.

### Его зона ответственности
- обновить одну бумагу: `refreshSecurity(isin)`;
- возможно дать список сохранённых бумаг;
- наблюдать актуальный список через `Flow`.

### Чего делать не должен
Repository не должен превращаться в orchestration engine для сложной refresh-session логики.

### Почему
Иначе repository начнёт смешивать:
- data access;
- network update;
- session progress;
- конкурентную политику.

Это слишком много для одного слоя.

---

## 10. Рекомендуемый контракт новой feature

Ниже — рекомендуемый набор новых сущностей.

### 10.1 Новый use case
```text
SmartRefreshWatchlistUseCase
```

### 10.2 Вспомогательные модели
```text
SmartRefreshRequest
SmartRefreshProgress
SmartRefreshItemResult
SmartRefreshSummary
SmartRefreshPolicy
```

### 10.3 Новые `UiAction`
Для watchlist экрана логично добавить:
- `StartSmartRefreshClicked`
- `CancelSmartRefreshClicked`
- optional: `RetryFailedRefreshItemsClicked`

### 10.4 Новые поля `UiState`
Например:
- `isSmartRefreshing: Boolean`
- `smartRefreshCompletedCount: Int`
- `smartRefreshTotalCount: Int`
- `refreshingIsins: Set<String>`
- `failedRefreshIsins: Set<String>`
- `lastSmartRefreshSummary: SmartRefreshSummary?`
- `smartRefreshSessionId: Long?`

### 10.5 Новые `UiEffect`
Например:
- `ShowSnackbar("Updated 12 of 15")`
- `ShowSnackbar("Refresh cancelled")`
- `ShowSnackbar("Nothing to refresh")`

---

## 11. Какая refresh policy рекомендуется

Фича называется **Smart Refresh**, значит она должна иметь явную стратегию выбора, что обновлять.

### Для первой версии
Рекомендуется начать с простого, но уже полезного варианта:

```text
Refresh all items in current watchlist, but skip items already refreshing.
```

### Для второй версии
Можно добавить `stale-only` стратегию:
- обновлять только бумаги, у которых `lastPriceUpdatedAt` старше заданного порога.

### Почему это полезно
Так feature будет расти естественно:
1. сначала выучить concurrency на `refresh all current items`;
2. потом добавить policy layer;
3. потом добавить автообновление и фильтрацию stale items.

---

## 12. Рекомендуемая стратегия concurrency

Это ключевой раздел документа.

---

## 12.1 Уровень `ViewModel`
На уровне `ViewModel` рекомендуется:
- хранить ссылку на текущий refresh `Job`;
- запускать refresh через `viewModelScope.launch`.

### Почему именно `launch`
Потому что здесь `ViewModel` управляет жизненным циклом процесса, а не ждёт немедленный single-result как return value.

---

## 12.2 Уровень `UseCase`
Внутри `SmartRefreshWatchlistUseCase` рекомендуется различать две модели.

### Модель A — `coroutineScope`
Подходит как учебный fail-fast режим.

Смысл:
- один child refresh упал исключением;
- вся refresh-session падает;
- остальные дочерние задачи отменяются.

### Модель B — `supervisorScope`
Подходит как продуктовый основной режим.

Смысл:
- один item refresh падает;
- остальные продолжают выполняться;
- в summary попадает частичный успех.

### Рекомендация
Для `Smart Refresh Watchlist` как продуктовой функции основной режим должен быть:

```text
supervisorScope + per-item async
```

А `coroutineScope` нужно осознанно реализовать хотя бы в отдельной экспериментальной ветке/тестах, чтобы прочувствовать разницу.

---

## 12.3 Почему `async` уместен здесь
У каждого item refresh есть:
- собственный suspend-сценарий;
- отдельный результат;
- независимое время выполнения.

Это классический случай для:
- запуска пачки child tasks;
- последующего ожидания результатов.

### Что именно важно понять
`async` здесь нужен не потому, что «так модно параллелить», а потому что:
- у каждой дочерней операции есть return value;
- parent должен агрегировать результаты.

---

## 13. Progress model

Чтобы feature ощущалась «smart», одного финального результата мало.

### Рекомендуемая progress-модель
Во время выполнения session должны существовать промежуточные обновления:
- сколько всего элементов нужно обновить;
- сколько уже завершилось;
- какие `isin` сейчас в процессе;
- какие завершились с ошибкой;
- какие завершились успешно.

### Почему это важно
Это позволяет:
- строить progress bar;
- подсвечивать item-level refresh;
- не превращать long-running refresh в чёрный ящик.

---

## 14. Какой тип данных должен возвращать use case

Для feature есть 2 базовых варианта.

### Вариант A — use case возвращает только финальный result
Подходит для очень простой реализации.

### Вариант B — use case отдаёт поток прогресса + финальный результат
Это лучше для `Smart Refresh Watchlist`.

### Рекомендация
Рекомендуется потоковая модель, концептуально такая:

```text
SmartRefreshWatchlistUseCase(...) -> Flow<SmartRefreshEvent>
```

Где `SmartRefreshEvent` может быть:
- `Started`
- `ItemStarted(isin)`
- `ItemSucceeded(isin)`
- `ItemFailed(isin, message)`
- `Progress(completed, total)`
- `Completed(summary)`
- `Cancelled`

### Почему это сильная архитектура
Так `ViewModel` может:
- обновлять `UiState` постепенно;
- реагировать на завершение session через один и тот же контракт;
- тестировать процесс по шагам, а не только финал.

---

## 15. Exception handling strategy

Нельзя оставлять этот вопрос неявным.

### 15.1 Ошибки item-level refresh
Ошибка обновления одной бумаги обычно **не должна ломать всю сессию**.

Рекомендуемое поведение:
- либо `refreshSecurity(isin)` уже возвращает `AppResult.Error`;
- либо thrown exception внутри item-task ловится и мапится в `SmartRefreshItemResult.Failure`.

### 15.2 Ошибки orchestration-уровня
Если падает сам orchestration-код, это уже ошибка всей session.

Примеры:
- некорректный входной список;
- ошибка формирования request;
- ошибка progress-pipeline;
- неучтённая runtime-проблема.

### Практическое правило
Нужно чётко различать:
- **business/data failure одного item**;
- **structural failure всей refresh-session**.

---

## 16. Cancellation strategy

Это один из центральных разделов для feature.

---

## 16.1 Cancellation по lifecycle
Если `WatchlistViewModel` уничтожается, активный smart refresh должен отменяться автоматически.

### Почему
Это естественное поведение `viewModelScope`.

### Чему это учит
- parent job cancel;
- child coroutines cancel;
- корректное завершение session.

---

## 16.2 Cancellation предыдущей session при старте новой
Если пользователь запускает новый smart refresh, старая session должна быть отменена.

### Рекомендуемое правило
В screen может быть только **одна активная smart refresh session**.

### Почему
Иначе появляются проблемы:
- конфликтующие progress updates;
- двойные запросы к одним и тем же бумагам;
- race conditions в UI.

---

## 16.3 Явная пользовательская cancellation
Отдельная кнопка `Cancel` — хорошая часть feature, потому что заставляет реализовать полный цикл управления `Job`.

### Ожидаемый результат
- `cancel()` вызывается явно;
- UI выходит из режима loading;
- пользователю показывается итоговый статус `Cancelled`.

---

## 16.4 Cooperative cancellation
Важно понимать, что cancellation в coroutines кооперативная.

Это значит:
- child tasks должны выполнять suspend-операции;
- не должны глотать `CancellationException` как обычную ошибку;
- не должны продолжать тяжёлую работу после отмены parent.

### Это особенно важно проверить
Если где-то будет `runCatching { ... }` без аккуратного отношения к `CancellationException`, cancellation может быть сломана логически.

---

## 17. UI/UX состояние фичи

Ниже рекомендуемая UX-модель первой версии.

### Когда smart refresh активен
UI показывает:
- кнопку `Cancel` вместо обычного `Refresh`;
- линейный progress indicator;
- текст вида `Refreshing 4 of 12`;
- optional item-level индикатор у конкретных карточек.

### Когда smart refresh завершился успешно
UI:
- убирает progress;
- показывает snackbar:
  - `12 items updated`.

### Когда есть partial failure
UI:
- не показывает blocking error screen;
- оставляет список как есть;
- показывает snackbar:
  - `Updated 10 of 12. 2 failed.`

### Когда refresh отменён
UI:
- снимает loading;
- показывает snackbar:
  - `Refresh cancelled`.

---

## 18. Сосуществование с текущим watchlist

Feature должна жить вместе с уже существующими сценариями:
- reactive list через `observeSavedSecurities()`;
- `swipe-to-delete`;
- переход в add screen;
- manual refresh button.

### Рекомендация
На первом этапе разделить понятия:
- `обычный refresh`
- `smart refresh`

Но продуктово в будущем лучше оставить только один главный путь — `Smart Refresh`.

### Почему
Иначе появится два очень похожих сценария с разной семантикой и разной concurrency-моделью, что будет путать пользователя и усложнять код.

---

## 19. Рекомендуемая эволюция feature по этапам

Чтобы реально изучить coroutines глубоко, фичу лучше делать по итерациям.

---

## Этап 1. Sequential smart refresh

### Цель
Сначала сделать session-модель без параллельности.

### Что даст
Позволит спокойно отработать:
- `launch`;
- `Job`;
- progress state;
- cancellation;
- базовую event-модель.

### Ограничение
Обновление пока идёт по одной бумаге.

---

## Этап 2. Parallel refresh через `coroutineScope + async`

### Цель
Понять fail-fast поведение.

### Что нужно увидеть руками
- один child task кидает исключение;
- scope падает;
- siblings отменяются.

### Зачем это делать, если продуктово так не надо
Чтобы реально прочувствовать structured concurrency, а не только прочитать теорию.

---

## Этап 3. Parallel refresh через `supervisorScope + async`

### Цель
Сделать продуктовую модель partial success.

### Что нужно увидеть руками
- один item не обновился;
- остальные завершились успешно;
- summary корректно показывает mixed result.

---

## Этап 4. Явная cancellation и restart-latest

### Цель
Довести управление job до уверенного уровня.

### Что нужно сделать
- кнопка `Cancel`;
- новый refresh отменяет старый;
- lifecycle тоже отменяет session.

---

## Этап 5. Retry failed items only

### Цель
Усложнить feature настолько, чтобы coroutine-мышление стало устойчивым.

### Что даст
Появятся дополнительные вопросы:
- как хранить failed set;
- как запускать только subset;
- как не ломать общий state.

---

## 20. Рекомендуемые сущности для документации и будущей реализации

### Domain / use case layer
- `SmartRefreshWatchlistUseCase`
- `SmartRefreshPolicy`
- `SmartRefreshEvent`
- `SmartRefreshSummary`
- `SmartRefreshItemResult`

### UI layer
- `WatchlistUiAction.StartSmartRefreshClicked`
- `WatchlistUiAction.CancelSmartRefreshClicked`
- `WatchlistUiState.isSmartRefreshing`
- `WatchlistUiState.refreshingIsins`
- `WatchlistUiState.failedRefreshIsins`
- `WatchlistUiState.smartRefreshProgressText`
- `WatchlistUiEffect.ShowSnackbar(...)`

### Optional utility layer
- `RefreshThrottlingPolicy`
- `RefreshConcurrencyConfig`
- `RefreshSessionIdGenerator`

---

## 21. Границы ответственности для coroutine API

Это отдельный важный раздел, чтобы не использовать coroutine primitives хаотично.

### `viewModelScope.launch`
Использовать для:
- запуска session из `ViewModel`;
- хранения управляемого `Job`;
- отмены/рестарта session.

### `coroutineScope`
Использовать для:
- учебного fail-fast варианта;
- сценариев, где failure любой дочерней операции должен валить весь orchestration.

### `supervisorScope`
Использовать для:
- продуктового smart refresh;
- изоляции item-level ошибок.

### `async`
Использовать для:
- конкурентных per-item refresh задач, у которых есть результат.

### Обычный `suspend` без `async`
Оставлять для:
- `refreshSecurity(isin)`;
- одиночных запросов;
- простых последовательных операций.

---

## 22. Что особенно важно изучить руками во время реализации

Ниже список вопросов, на которые желательно ответить не теоретически, а кодом и тестами.

### Про `launch`
- чем `launch` отличается от `async` по смыслу;
- где хранить `Job`;
- как отменить конкретную session.

### Про `async`
- когда ошибка из child становится видимой;
- что происходит при `awaitAll()`;
- чем отличается обработка `AppResult.Error` и thrown exception.

### Про `coroutineScope`
- действительно ли одна ошибка отменяет siblings;
- как это отражается в UI.

### Про `supervisorScope`
- почему siblings не отменяются;
- где всё равно надо явно собирать failure results.

### Про exception propagation
- какие ошибки должны пробрасываться, а какие мапиться;
- чем плох бездумный `runCatching` вокруг всего подряд.

### Про cancellation
- как выглядит отмена при уходе со screen;
- как отличить `CancellationException` от обычной ошибки;
- что делать с уже завершёнными child results.

---

## 23. Что стоит протестировать

Фича очень хорошо подходит для unit-тестов и coroutine-тестов.

### 23.1 Успешная session
- все item refresh завершаются успешно;
- summary показывает полный успех;
- UI выходит из loading.

### 23.2 Partial failure
- часть item refresh возвращает ошибку;
- остальные завершаются;
- итоговый summary корректен.

### 23.3 Fail-fast режим через `coroutineScope`
- одна child coroutine падает exception;
- siblings отменяются;
- session завершается как failed.

### 23.4 Supervisor режим
- одна child coroutine падает exception;
- остальные продолжают;
- session остаётся живой.

### 23.5 Cancellation по кнопке
- session отменяется;
- прогресс больше не обновляется;
- UI показывает cancelled state.

### 23.6 Cancellation по lifecycle
- `ViewModel` cleared;
- session отменяется;
- новых progress updates больше нет.

### 23.7 Restart latest
- старт новой session отменяет предыдущую;
- в UI не смешиваются progress двух запусков.

### 23.8 Пустой список
- refresh не запускается;
- пользователь получает понятное сообщение.

---

## 24. Рекомендуемый порядок внедрения

### Шаг 1
Зафиксировать продуктовый UX:
- где кнопка `Smart Refresh`;
- будет ли кнопка `Cancel`;
- будет ли item-level progress.

### Шаг 2
Добавить новые `UiAction`/`UiState` поля под session-based refresh.

### Шаг 3
Выделить `SmartRefreshWatchlistUseCase` как отдельный сценарий.

### Шаг 4
Сделать простую sequential версию.

### Шаг 5
Добавить parallel-вариант через `async`.

### Шаг 6
Осознанно сравнить `coroutineScope` и `supervisorScope` на практике.

### Шаг 7
Зафиксировать продуктовый выбор: основной режим = `supervisorScope`.

### Шаг 8
Добавить явную cancellation и restart-latest.

### Шаг 9
Добавить summary/snackbar и тесты.

---

## 25. Что является хорошим финальным результатом

Можно считать feature архитектурно удачной, если выполняются все условия:
- watchlist продолжает получать данные реактивно из БД;
- smart refresh имеет отдельную session-модель;
- `ViewModel` управляет только orchestration lifecycle, а не data-layer деталями;
- use case является основным местом coroutine orchestration;
- item-level ошибки не ломают весь refresh;
- cancellation работает предсказуемо;
- новый запуск не создаёт хаос из параллельных jobs;
- пользователь понимает, что происходит на экране;
- разработчик реально освоил разницу между `launch`, `async`, `coroutineScope`, `supervisorScope`, exception propagation и cancellation.

---

## 26. Итог

`Smart Refresh Watchlist` — это очень сильная feature и с продуктовой, и с учебной точки зрения.

Она хороша тем, что заставляет пройти через полный набор важных coroutine-концепций не в абстрактных примерах, а в реальном сценарии приложения:
- управляемый `Job` в `ViewModel`;
- конкурентные дочерние задачи через `async`;
- сравнение `coroutineScope` и `supervisorScope`;
- осознанную обработку ошибок;
- cancellation по lifecycle и по действию пользователя.

Главная практическая рекомендация для этого проекта:

```text
Список данных остаётся реактивным через Room Flow.
Smart refresh становится отдельной session-based feature.
ViewModel управляет жизненным циклом session.
UseCase управляет coroutine orchestration.
Product mode строится на supervisorScope.
```

Если цель — не просто «добавить refresh», а действительно прокачать coroutines до твёрдого уровня, эта фича подходит очень хорошо.


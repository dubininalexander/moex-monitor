# Архитектура `SecurityRepository`

Документ описывает **текущий repository-слой** проекта. В коде используется интерфейс `SecurityRepository` и его реализация `SecurityRepositoryImpl`. Старое название `SecuritiesRepository` больше не соответствует текущему коду.

---

## 1. Место `SecurityRepository` в архитектуре

Текущая цепочка зависимостей:

```text
UI -> ViewModel -> UseCase -> SecurityRepository
    -> SecurityRepositoryImpl
        -> MoexRemoteDataSource
        -> SecuritiesLocalDataSource
        -> PriceSnapshotLocalDataSource
```

Что это означает:
- `ViewModel` и `Composable` не знают про `DAO`, `Retrofit` и raw-ответы `MOEX`;
- use case зависят только от интерфейса `SecurityRepository`;
- именно repository решает, какие локальные и удалённые источники нужно использовать.

---

## 2. Где лежит интерфейс и реализация

### Интерфейс
Файл: `app/src/main/java/com/moexmonitor/app/domain/repository/SecurityRepository.kt`

### Реализация
Файл: `app/src/main/java/com/moexmonitor/app/data/repository/SecurityRepositoryImpl.kt`

Binding в Hilt:

```text
SecurityRepository <- SecurityRepositoryImpl
```

Это позволяет верхним слоям зависеть от контракта, а не от конкретного класса.

---

## 3. Публичный контракт `SecurityRepository`

Текущий интерфейс содержит следующие методы:

```text
addSecurityByIsin(isin): AppResult<Long>
getSavedSecurities(): AppResult<List<SavedSecurity>>
observeSavedSecurities(): Flow<List<SavedSecurity>>
getSavedSecurityByIsin(isin): AppResult<SavedSecurity>
removeSecurity(isin): AppResult<Int>
refreshSecurity(isin): AppResult<SavedSecurity>
getSecurityPriceChart(security, days): AppResult<List<PriceCandle>>
refreshAllSecurities(): AppResult<List<AppResult<SavedSecurity>>>
getSecuritiesCount(): AppResult<Long>
```

Из этого видно, что repository в текущем проекте покрывает сразу три направления:
- watchlist CRUD;
- refresh и рыночные данные;
- данные для detail screen и графика.

---

## 4. Зависимости `SecurityRepositoryImpl`

Текущий конструктор:

```text
SecurityRepositoryImpl(
    moexRemoteDataSource,
    securitiesLocalDataSource,
    priceSnapshotLocalDataSource,
)
```

### `MoexRemoteDataSource`
Используется для:
- resolve бумаги по `ISIN`;
- загрузки текущих данных по сохранённым `market + boardId + secId`;
- загрузки свечей графика.

### `SecuritiesLocalDataSource`
Используется для:
- получения списка бумаг;
- поиска по `ISIN`;
- insert/delete бумаг;
- проверки количества бумаг;
- доступа к metadata сохранённой бумаги.

### `PriceSnapshotLocalDataSource`
Используется для:
- чтения последнего snapshot-а;
- insert/update snapshot-а;
- реактивного наблюдения snapshot-ов.

### Мапперы
Repository также опирается на mapper-слой:
- `ShareResponseResultToSavedSecurityEntityMapper`
- `BondResponseResultToSavedSecurityEntityMapper`
- `SavedSecurityEntityToSavedSecurityMapper`

---

## 5. Основная ответственность repository

### Что repository делает сейчас

#### 5.1 Оркестрирует local + remote
Repository решает:
- когда идти в локальную БД;
- когда обращаться к `MOEX`;
- как соединить metadata бумаги и price snapshot в `SavedSecurity`.

#### 5.2 Скрывает детали идентификаторов MOEX
Верхний слой работает с `ISIN`, а repository хранит и использует:
- `secid`
- `market`
- `effectiveBoardId`

Это позволяет не делать повторный resolve при каждом refresh.

#### 5.3 Реализует предметные правила watchlist
В коде уже зафиксированы правила:
- максимум `50` бумаг;
- запрет дубликатов по `ISIN`;
- сохранение бумаги и initial snapshot после успешного resolve;
- удаление по `ISIN`.

#### 5.4 Возвращает доменные модели
Repository не отдаёт наружу `Entity`, DTO или raw network responses. Основная модель возврата — `SavedSecurity`.

---

## 6. Чего repository не делает

Текущий repository **не должен** и **не делает**:
- UI-форматирование цены, дат и процентов;
- навигацию;
- построение Compose state;
- управление `Job` smart refresh-сессии;
- хранение search query / filter / sort состояния watchlist;
- отдельную orchestration-логику smart refresh уровня экрана.

Это важно: сложная конкурентная логика watchlist вынесена в `SmartRefreshSecuritiesUseCases`, а не зашита внутрь repository.

---

## 7. Реализованные сценарии repository

### 7.1 `addSecurityByIsin(isin)`

Что делает внутри:
1. получает количество уже сохранённых бумаг;
2. проверяет лимит `50`;
3. проверяет дубликат по `ISIN`;
4. вызывает `MoexRemoteDataSource.getStockInfoByIsin(isin)`;
5. в зависимости от типа бумаги сохраняет `SavedSecurityEntity`;
6. best-effort сохраняет первый `PriceSnapshotEntity`;
7. возвращает `AppResult<Long>` с id новой записи.

Особенность:
- если initial snapshot не сохранился, сама бумага всё равно остаётся сохранённой, а ошибка snapshot-а логируется как warning.

### 7.2 `getSavedSecurities()`

Что делает внутри:
1. читает список `SavedSecurityEntity`;
2. для каждой бумаги читает последний snapshot;
3. маппит всё в `SavedSecurity`.

Это обычный snapshot-read сценарий, не реактивный.

### 7.3 `observeSavedSecurities()`

Это основной watchlist pipeline.

Что делает внутри:
1. подписывается на `observeAllStocks()`;
2. подписывается на `observeAllPriceSnapshots()`;
3. объединяет потоки через `combine`;
4. выбирает последний snapshot по `securityId`;
5. строит `List<SavedSecurity>`;
6. выполняет mapping на `Dispatchers.Default`.

Именно этот метод является основой текущего реактивного списка в `WatchlistViewModel`.

### 7.4 `getSavedSecurityByIsin(isin)`

Используется для detail screen.

Что делает:
- читает бумагу из local storage;
- читает последний snapshot;
- возвращает один `SavedSecurity`.

### 7.5 `removeSecurity(isin)`

Что делает:
- удаляет бумагу по `ISIN`;
- возвращает `AppResult<Int>` с количеством удалённых записей;
- при `0` строках возвращает ошибку "не найдено".

Удаление snapshot-ов происходит каскадно через `ForeignKey(onDelete = CASCADE)` на уровне БД.

### 7.6 `refreshSecurity(isin)`

Это ключевой single-item refresh сценарий.

Что делает:
1. находит локально сохранённую бумагу;
2. преобразует строковый `market` в enum `Market`;
3. вызывает `getStockInfoByBoardIdAndSecId(...)` по уже сохранённым `market + effectiveBoardId + secid`;
4. обновляет или вставляет snapshot;
5. возвращает обновлённый `SavedSecurity`.

Важно:
- repository **не делает новый resolve по `ISIN`**, если бумага уже сохранена;
- это снижает лишние запросы и соответствует текущей модели БД.

### 7.7 `getSecurityPriceChart(security, days)`

Используется для detail screen.

Что делает:
- валидирует `days > 0`;
- преобразует `market` в enum `Market`;
- рассчитывает `from/till` на основе текущей даты;
- вызывает `MoexRemoteDataSource.getPriceCandles(...)`;
- возвращает `List<PriceCandle>`.

Сейчас свечи не кэшируются локально и каждый раз запрашиваются из сети.

### 7.8 `refreshAllSecurities()`

Что делает:
1. получает список бумаг через `getSavedSecurities()`;
2. последовательно вызывает `refreshSecurity(isin)` для каждой бумаги;
3. возвращает `AppResult<List<AppResult<SavedSecurity>>>`.

Важно понимать: это **не** smart refresh orchestration. Это простой bulk refresh API.

### 7.9 `getSecuritiesCount()`

Тонкая обёртка над local source, возвращающая количество бумаг.

---

## 8. Обработка ошибок

Repository использует `AppResult` как единый контракт возврата.

### Уровни ошибок, которые реально покрыты
- превышен лимит 50 бумаг;
- дубликат `ISIN`;
- бумага не найдена локально;
- unsupported market value;
- ошибки MOEX-запросов;
- ошибки локального хранилища;
- непредвиденные исключения.

### Отношение к `CancellationException`
В коде `CancellationException` явно пробрасывается дальше и не мапится в обычную ошибку.

Это особенно важно для smart refresh и корректной отмены coroutine-сценариев.

---

## 9. Как repository взаимодействует со smart refresh

Smart refresh построен поверх обычного repository API:

```text
SmartRefreshSecuritiesUseCases
    -> SecurityRepository.getSavedSecurities()
    -> parallel SecurityRepository.refreshSecurity(isin)
```

То есть repository остаётся относительно простым и переиспользуемым:
- он умеет обновить одну бумагу;
- orchestration множества параллельных обновлений живёт вне него.

Это хорошее разделение ответственности для текущего проекта.

---

## 10. Что важно не путать с прежними планами

В текущем коде:
- используется **`SecurityRepository`**, а не `SecuritiesRepository`;
- watchlist уже реактивный через `observeSavedSecurities()`;
- repository покрывает не только CRUD, но и chart/refresh/detail use cases;
- AI-анализ живёт в отдельном `GigaChatRepository`, а не в `SecurityRepository`.

---

## 11. Итог

`SecurityRepository` в текущем проекте — это центральный data-facing контракт для всех сценариев работы с бумагами:
- добавление по `ISIN`;
- хранение watchlist;
- реактивное наблюдение списка;
- single-item refresh;
- bulk refresh;
- загрузка свечей для графика;
- выборка одной бумаги для detail screen.

Главная практическая формула его роли сейчас такая:

```text
SecurityRepository скрывает локальную БД, сетевые детали MOEX,
маппинг snapshot-ов и правила работы с сохранёнными бумагами,
но не берёт на себя screen-level orchestration.
```

Именно так repository устроен в текущем коде `MOEX Monitor`.

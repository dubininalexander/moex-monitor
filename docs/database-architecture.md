# Архитектура локальной базы данных `MOEX Monitor`

Документ описывает **текущее состояние локального слоя хранения** в приложении. База данных уже реализована на `Room` и используется как источник истины для watchlist и последних snapshot-данных по бумагам.

---

## 1. Роль `Room` в текущей архитектуре

Локальная БД используется не как вспомогательный кеш, а как основа пользовательского сценария:
- watchlist хранится локально;
- список бумаг отображается реактивно из `Room Flow`;
- последняя цена и связанные рыночные поля читаются из snapshot-таблицы;
- refresh обновляет БД, а не UI напрямую.

Текущий поток данных:

```text
UI / ViewModel
    -> UseCase
        -> SecurityRepository
            -> LocalDataSource / RemoteDataSource
                -> Room / MOEX API
```

И обратно:

```text
Room Flow
    -> SecurityRepository.observeSavedSecurities()
        -> ObserveSavedSecuritiesUseCase
            -> WatchlistViewModel
                -> WatchlistUiState
```

---

## 2. `AppDatabase`

Файл: `app/src/main/java/com/moexmonitor/app/data/db/AppDatabase.kt`

Текущая конфигурация:

```kotlin
@Database(
    entities = [SavedSecurityEntity::class, PriceSnapshotEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase()
```

В БД сейчас две сущности:
- `SavedSecurityEntity`
- `PriceSnapshotEntity`

Публичные DAO:
- `savedSecurityDao()`
- `priceSnapshotDao()`

---

## 3. Сущности базы данных

### 3.1 `SavedSecurityEntity`
Файл: `data/db/entity/SavedSecurityEntity.kt`

Таблица:

```text
security_entities
```

Назначение:
- хранит бумагу, которую пользователь добавил в watchlist;
- фиксирует идентификаторы, необходимые для дальнейших refresh-запросов без нового resolve по `ISIN`.

Поля:
- `id: Long`
- `isin: String`
- `secid: String`
- `shortName: String`
- `fullName: String`
- `type: String`
- `group: String`
- `market: String`
- `primaryBoardId: String?`
- `marketPriceBoardId: String?`
- `effectiveBoardId: String`
- `addedAt: Long`
- `lastResolvedAt: Long`

Индексы:
- `isin` — `UNIQUE`
- `secid`
- `market`

Практический смысл таблицы:
- `ISIN` остаётся пользовательским ключом;
- `secid + market + effectiveBoardId` используются для регулярных обновлений;
- повторный resolve по `ISIN` при каждом refresh не нужен.

### 3.2 `PriceSnapshotEntity`
Файл: `data/db/entity/PriceSnapshotEntity.kt`

Таблица:

```text
price_snapshot
```

Назначение:
- хранит последние полученные рыночные данные по бумаге;
- содержит как общие для акций/облигаций поля, так и bond-specific nullable-поля.

Поля:
- `id: Long`
- `securityId: Long`
- `lastPrice: Double?`
- `openPrice: Double?`
- `lowPrice: Double?`
- `highPrice: Double?`
- `changePercent: Double?`
- `volumeToday: Long?`
- `yield: Double?`
- `effectiveYield: Double?`
- `couponValue: Double?`
- `nextCouponDate: String?`
- `accruedInterest: Double?`
- `maturityDate: String?`
- `updatedAt: Long`

Индексы:
- `security_id`
- `updated_at`

Связь:
- внешний ключ на `SavedSecurityEntity.id`;
- `onDelete = CASCADE`.

---

## 4. Фактическая модель хранения snapshot-ов

Схема допускает связь:

```text
SavedSecurityEntity (1) -> (N) PriceSnapshotEntity
```

Но в текущем репозитории используется упрощённая стратегия:
- если snapshot для бумаги отсутствует — выполняется `insert`;
- если snapshot уже есть — выполняется `update` существующей записи;
- для чтения берётся запись с максимальным `updated_at`.

Практически это означает:
- структура БД позволяет хранить историю;
- текущая логика приложения в основном поддерживает **последний актуальный snapshot** на бумагу.

Это важно: архитектурно таблица подготовлена под возможную историю, но UI и repository сейчас ориентированы на последнее состояние.

---

## 5. DAO-слой

### 5.1 `SavedSecurityDao`
Файл: `data/db/dao/SavedSecurityDao.kt`

Текущие методы:
- `getAllStocks()`
- `observeAllStocks()`
- `getSecurityByIsin(isin)`
- `getSecurityById(id)`
- `insertNewSecurity(security)`
- `updateSecurity(security)`
- `deleteSecurity(security)`
- `deleteSecurityByIsin(isin)`
- `getSecuritiesCount()`

Что важно:
- DAO не знает ничего про `MOEX API`;
- DAO не содержит бизнес-правил лимита, дубликатов или refresh-policy;
- `observeAllStocks()` отдаёт `Flow<List<SavedSecurityEntity>>` и используется в watchlist pipeline.

### 5.2 `PriceSnapshotDao`
Файл: `data/db/dao/PriceSnapshotDao.kt`

Текущие методы:
- `insertNewPriceSnapshot(...)`
- `updatePriceSnapshot(...)`
- `getPriceSnapshot(securityId)`
- `getAllPriceSnapshots()`
- `observeAllPriceSnapshots()`
- `deletePriceSnapshot(...)`

Особенности:
- `getPriceSnapshot(securityId)` возвращает последнюю запись по `updated_at DESC LIMIT 1`;
- `observeAllPriceSnapshots()` используется вместе с `observeAllStocks()` в репозитории;
- специальных relation-DAO или join-query сейчас нет.

---

## 6. Local data source слой

Пакет: `data/datasource/local/`

### `SecuritiesLocalDataSource`
Оборачивает `SavedSecurityDao` и предоставляет:
- чтение списка;
- наблюдение `Flow`;
- поиск по `isin` и `id`;
- insert / update / delete;
- подсчёт количества бумаг.

### `PriceSnapshotLocalDataSource`
Оборачивает `PriceSnapshotDao` и предоставляет:
- insert / update snapshot;
- чтение последнего snapshot по бумаге;
- наблюдение всех snapshot-ов;
- удаление snapshot-а.

Оба data source:
- инкапсулируют детали `DAO`;
- выполняют blocking operations через `withContext(Dispatchers.IO)`;
- не содержат бизнес-логики уровня сценария.

---

## 7. Как локальный слой используется в `SecurityRepositoryImpl`

Файл: `data/repository/SecurityRepositoryImpl.kt`

### При добавлении бумаги
Репозиторий:
1. проверяет текущий `count` через `SecuritiesLocalDataSource`;
2. проверяет дубликат по `ISIN`;
3. получает данные из `MoexRemoteDataSource`;
4. сохраняет `SavedSecurityEntity`;
5. пытается сохранить первый `PriceSnapshotEntity`.

### При чтении списка
Репозиторий:
1. берёт список `SavedSecurityEntity`;
2. для каждой бумаги получает последний snapshot;
3. маппит всё в доменную модель `SavedSecurity`.

### При реактивном наблюдении списка
Репозиторий комбинирует:
- `observeAllStocks()`
- `observeAllPriceSnapshots()`

через `combine`, затем для каждой бумаги выбирает последний snapshot и строит `List<SavedSecurity>`.

### При refresh одной бумаги
Репозиторий:
1. находит сохранённую бумагу локально;
2. использует сохранённые `market`, `effectiveBoardId`, `secid`;
3. получает свежие данные из `MOEX`;
4. обновляет или вставляет snapshot;
5. возвращает доменную модель с уже сохранённым локальным состоянием.

### При удалении бумаги
Используется `deleteSecurityByIsin(isin)`.

Так как у `PriceSnapshotEntity` настроен `ForeignKey(... onDelete = CASCADE)`, связанные snapshot-записи удаляются автоматически на уровне БД.

---

## 8. Почему отдельная snapshot-таблица — правильное решение

Отдельная таблица `price_snapshot` нужна по нескольким причинам:
- не смешивает идентичность бумаги и изменяемые рыночные данные;
- позволяет в будущем хранить историю без изменения основной таблицы бумаг;
- упрощает удаление/обновление snapshot-ов отдельно от metadata инструмента;
- отражает реальную доменную модель: бумага и её рыночное состояние — не одно и то же.

Это важное отличие от упрощённых ранних схем, где всё могло бы лежать в одной таблице.

---

## 9. Что сейчас отсутствует в DB-архитектуре

В текущем коде **нет**:
- отдельной relation-модели `SavedSecurityWithLastSnapshot`;
- специальных SQL join/query для готового UI-моделя;
- отдельной таблицы истории свечей графика;
- отдельной таблицы AI-анализов;
- миграций, описанных в документации — в коде видна только `version = 2`.

Это означает, что текущая реализация сознательно остаётся простой:
- watchlist + последний snapshot;
- история графика загружается из сети по запросу;
- AI-результат пока живёт только в памяти `SecurityDetailsUiState`.

---

## 10. Архитектурные выводы

Текущая DB-архитектура проекта строится вокруг идеи:

```text
Saved security metadata хранится отдельно.
Latest market snapshot хранится отдельно.
UI читает доменную модель, собранную поверх обеих таблиц.
```

Это даёт приложению:
- устойчивый локальный watchlist;
- реактивное обновление списка через `Flow`;
- основу для offline-поведения списка;
- возможность эволюции в сторону истории и richer local caching без слома текущей модели.

---

## 11. Итог

Локальная БД `MOEX Monitor` в текущем коде — это рабочий двухтабличный `Room`-слой:
- `security_entities` хранит состав watchlist и идентификаторы для refresh;
- `price_snapshot` хранит последние рыночные данные;
- `DAO` дают низкоуровневый доступ;
- local data source изолирует `Room` API;
- `SecurityRepositoryImpl` собирает из этого доменную модель `SavedSecurity` и реактивный watchlist pipeline.

Именно такая схема соответствует текущему состоянию проекта.

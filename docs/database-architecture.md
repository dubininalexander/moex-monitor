# Архитектура локальной базы данных: MOEX Monitor

Документ описывает рекомендуемую структуру локальной базы данных приложения `MOEX Monitor` на базе `Room`.

Цель документа — зафиксировать:
- какие сущности должны храниться локально;
- какова роль `Entity`, `DAO`, `LocalDataSource`, `Repository`;
- какие связи и сценарии доступа к данным нужны для MVP;
- как встроить локальную БД в уже существующий `MOEX remote` слой.

---

## 1. Зачем приложению локальная БД

Локальная БД нужна не просто как кэш, а как основа пользовательского сценария.

После интеграции с `MOEX API` приложение уже умеет:
- искать бумагу по `ISIN`;
- определять её тип;
- получать текущие данные по акции или облигации.

Но для реального приложения этого недостаточно. Нужна возможность:
- сохранить список бумаг пользователя;
- быстро показывать список при запуске приложения;
- хранить последние полученные данные;
- переживать отсутствие сети;
- не выполнять повторный поиск по `ISIN` при каждом обновлении.

Именно для этого вводится `Room`.

---

## 2. Роль локальной БД в общей архитектуре

Поток данных должен выглядеть так:

```text
UI / ViewModel
    -> UseCase
        -> Repository
            -> LocalDataSource / RemoteDataSource
                -> DAO / Room / MOEX API
```

### Что это значит по слоям

#### `RemoteDataSource`
Отвечает за доступ к `MOEX API`:
- поиск бумаги по `ISIN`;
- получение текущих данных;
- парсинг ответа;
- mapping remote response в data-модели.

#### `LocalDataSource`
Отвечает за доступ к локальной БД:
- сохранение бумаг;
- чтение списка;
- сохранение snapshot-ов цены;
- чтение последних snapshot-ов.

#### `Repository`
Скрывает от верхних слоёв:
- откуда пришли данные: из сети или из БД;
- когда нужен сетевой запрос;
- когда можно использовать локальные данные;
- как объединить локальные сущности и сетевые результаты.

---

## 3. Основные сущности БД для MVP

Для первого рабочего этапа достаточно двух основных таблиц.

### 3.1 `SavedSecurityEntity`
Хранит бумаги, которые пользователь добавил в watchlist.

Это не просто `ISIN`, а уже результат успешного resolve из `MOEX`.

#### Зачем хранить эту сущность
Чтобы не выполнять поиск по `ISIN` при каждом обновлении.
После первого поиска нужно сохранить ключевые идентификаторы, необходимые для дальнейших запросов.

#### Рекомендуемые поля
- `id: Long` — локальный primary key;
- `isin: String` — уникальный идентификатор бумаги, вводимый пользователем;
- `secid: String` — идентификатор бумаги в `MOEX`;
- `shortName: String` — короткое имя;
- `fullName: String` — полное имя;
- `type: String` — тип бумаги из remote модели;
- `group: String` — группа инструмента (`stock_shares`, `stock_bonds` и т.п.);
- `market: String` — нормализованный рынок (`shares`, `bonds`);
- `primaryBoardId: String?` — board из search response;
- `marketPriceBoardId: String?` — board с приоритетом для market data;
- `effectiveBoardId: String` — уже вычисленный board для последующих запросов;
- `addedAt: Long` — timestamp добавления;
- `lastResolvedAt: Long` — когда бумага была последний раз успешно разрешена через `ISIN`.

#### Ограничения
- `isin` должен быть `UNIQUE`;
- индексы нужны минимум для:
  - `isin`
  - `secid`
  - `market`

---

### 3.2 `PriceSnapshotEntity`
Хранит последний полученный snapshot рыночных данных.

На MVP можно хранить только актуальное состояние или ограниченную историю.

#### Зачем хранить snapshot
Чтобы:
- быстро показывать список бумаг без нового запроса в сеть;
- иметь offline fallback;
- отображать время последнего обновления;
- позже при желании расширить хранение до истории.

#### Рекомендуемые поля
- `id: Long` — primary key;
- `securityId: Long` — внешний ключ на `SavedSecurityEntity.id`;
- `lastPrice: Double?` — последняя цена;
- `openPrice: Double?` — цена открытия;
- `lowPrice: Double?` — минимум;
- `highPrice: Double?` — максимум;
- `changePercent: Double?` — изменение в процентах;
- `volumeToday: Long?` — объём;
- `yield: Double?` — доходность для облигаций, если доступна;
- `effectiveYield: Double?` — эффективная доходность для облигаций, если доступна;
- `couponValue: Double?` — купон, если применимо;
- `nextCouponDate: String?` — дата ближайшего купона;
- `accruedInterest: Double?` — НКД;
- `maturityDate: String?` — дата погашения;
- `updatedAt: Long` — время получения snapshot.

#### Почему часть полей nullable
Потому что акции и облигации имеют разные наборы полей.
Одна таблица snapshot-ов для MVP допустима, если часть bond-specific полей nullable.

#### Индексы
- `securityId`
- `updatedAt`

#### Связь
- `Many snapshots -> one saved security`

---

## 4. Связи между сущностями

Минимальная связь для MVP:

```text
SavedSecurityEntity (1) ---- (N) PriceSnapshotEntity
```

### Практический смысл
- одна бумага хранится в таблице сохранённых инструментов;
- для неё можно хранить один или несколько snapshot-ов цены.

### Варианты хранения

#### Вариант A — только последний snapshot
Самый простой вариант для начала.

Плюсы:
- меньше данных;
- проще DAO;
- проще UI списка.

Минусы:
- нет истории.

#### Вариант B — ограниченная история
Например хранить последние N snapshot-ов на бумагу.

Плюсы:
- можно позже использовать для графика или detail screen.

Минусы:
- сложнее чистка данных.

### Рекомендация для MVP
Начать с хранения последнего snapshot-а или маленького хвоста истории.
Если хотите сделать минимально просто, храните только актуальный snapshot на бумагу.

---

## 5. DAO: зачем они нужны и что должны делать

`DAO` (`Data Access Object`) — это слой доступа к таблицам БД.

Смысл `DAO`:
- инкапсулировать SQL и работу с `Room`;
- не пускать верхние слои напрямую в базу;
- держать операции чтения/записи централизованно.

### Что DAO не должен делать
`DAO` не должен:
- знать про `MOEX API`;
- ходить в сеть;
- решать бизнес-правила уровня приложения;
- решать, когда брать данные из локального кэша, а когда из сети.

Это ответственность `Repository`.

---

## 6. Рекомендуемые DAO для первого этапа

### 6.1 `SavedSecurityDao`
Работает с таблицей `SavedSecurityEntity`.

#### Логически должен уметь
- получить все сохранённые бумаги;
- получить бумагу по `isin`;
- получить бумагу по `id`;
- вставить бумагу;
- обновить бумагу;
- удалить бумагу;
- получить количество бумаг в watchlist.

#### Для каких сценариев это нужно
- добавление бумаги;
- проверка дубликатов;
- контроль лимита 50 бумаг;
- чтение списка бумаг;
- удаление бумаги.

---

### 6.2 `PriceSnapshotDao`
Работает с таблицей `PriceSnapshotEntity`.

#### Логически должен уметь
- вставить snapshot;
- обновить последний snapshot;
- получить последний snapshot по `securityId`;
- получить список последних snapshot-ов для всех бумаг;
- удалить snapshot-ы по бумаге;
- при хранении истории — удалить старые snapshot-ы.

#### Для каких сценариев это нужно
- refresh одной бумаги;
- refresh всех бумаг;
- показ списка с последней ценой;
- offline fallback.

---

## 7. Нужны ли relation-модели

Да, для списка бумаг relation-модель будет полезна.

### Пример логики relation
Нужен объект, который читает:
- `SavedSecurityEntity`
- плюс последний `PriceSnapshotEntity`

и возвращает их вместе.

### Зачем это нужно
Чтобы `Repository` не делал вручную много запросов и join-логику на верхнем уровне.

### Рекомендуемая relation-модель
Например по смыслу:
- `SavedSecurityWithLastSnapshot`

Она пригодится для:
- главного экрана списка;
- офлайн-режима;
- будущего `ObserveSavedSecuritiesUseCase`.

---

## 8. Локальный data source

Между `DAO` и `Repository` удобно добавить `LocalDataSource`.

### Зачем он нужен
Чтобы `Repository` не работал напрямую с несколькими DAO и не знал детали `Room` API.

### Рекомендуемые классы
- `SecuritiesLocalDataSource`
- `PriceSnapshotLocalDataSource`

или один объединённый local data source, если хотите стартовать проще.

### Что он должен делать
- оборачивать вызовы DAO;
- предоставлять более предметные методы;
- работать только с локальным хранилищем.

### Чего он не должен делать
- вызывать `MOEX API`;
- решать бизнес-правила добавления бумаги;
- выбирать источник данных между local и remote.

---

## 9. Repository поверх local и remote

Следующий слой после `DAO` и `LocalDataSource` — `Repository`.

### Зачем он нужен
Он скрывает от верхних слоёв:
- сеть это или база;
- как происходит синхронизация;
- как данные из `MOEX` превращаются в локальные записи;
- как получить кэшированные данные при ошибке сети.

### На уровне сценариев `Repository` должен уметь
- добавить бумагу по `ISIN`;
- получить список сохранённых бумаг;
- удалить бумагу;
- обновить данные по одной бумаге;
- обновить данные по всем бумагам;
- получить детали бумаги;
- вернуть кэшированные данные при отсутствии сети.

### Важное правило
`ViewModel` и `UseCase` не должны напрямую работать ни с `DAO`, ни с `MoexRemoteDataSource`.
Они должны обращаться к `Repository`.

---

## 10. Рекомендуемая структура папок для БД

Внутри `app/src/main/java/com/moexmonitor/app/data/` структура может быть такой:

```text
data/
├── db/
│   ├── AppDatabase.kt
│   ├── dao/
│   │   ├── SavedSecurityDao.kt
│   │   └── PriceSnapshotDao.kt
│   ├── entity/
│   │   ├── SavedSecurityEntity.kt
│   │   └── PriceSnapshotEntity.kt
│   ├── relation/
│   │   └── SavedSecurityWithLastSnapshot.kt
│   └── mapper/
│       ├── SavedSecurityEntityMapper.kt
│       ├── PriceSnapshotEntityMapper.kt
│       └── SavedSecurityWithLastSnapshotMapper.kt
├── datasource/
│   ├── local/
│   │   ├── SecuritiesLocalDataSource.kt
│   │   └── PriceSnapshotLocalDataSource.kt
│   └── remote/
│       └── MoexRemoteDataSource.kt
└── repository/
    └── SecuritiesRepositoryImpl.kt
```

---

## 11. Как будет работать основной сценарий через БД

### 11.1 Добавление бумаги по `ISIN`
Поток такой:

```text
UI -> ViewModel -> AddSecurityByIsinUseCase -> Repository
    -> LocalDataSource / DAO: проверить дубликат и лимит
    -> RemoteDataSource: resolve по ISIN и получить current info
    -> LocalDataSource / DAO: сохранить SavedSecurityEntity
    -> LocalDataSource / DAO: сохранить первый PriceSnapshotEntity
```

### 11.2 Загрузка списка бумаг

```text
UI -> ViewModel -> ObserveSavedSecuritiesUseCase -> Repository
    -> LocalDataSource / DAO: получить список SavedSecurity + last snapshot
```

### 11.3 Refresh всех бумаг

```text
UI -> ViewModel -> RefreshAllSecuritiesUseCase -> Repository
    -> LocalDataSource / DAO: получить список сохранённых бумаг
    -> RemoteDataSource: обновить каждую бумагу по secid/effectiveBoardId/market
    -> LocalDataSource / DAO: обновить snapshot-ы
```

### 11.4 Offline fallback

```text
Repository
    -> пробует обновить remote данные
    -> если ошибка сети: возвращает локальные snapshot-ы
```

---

## 12. Почему важно хранить `secid`, `market` и `effectiveBoardId`

Это одно из ключевых архитектурных решений.

После первого resolve по `ISIN` нужно сохранить:
- `secid`
- `market`
- `effectiveBoardId`

### Почему
Потому что без этого при каждом refresh пришлось бы:
1. снова искать бумагу по `ISIN`;
2. снова выбирать лучшего кандидата;
3. снова вычислять board.

Это лишняя нагрузка на сеть и лишняя логика.

### Правильная стратегия
- `ISIN` нужен как пользовательский ключ;
- `secid + market + effectiveBoardId` нужны как runtime ключи для регулярного обновления.

---

## 13. Что пока не нужно усложнять

Для MVP пока не обязательно добавлять:
- отдельную таблицу истории цен за большой период;
- relation-модели под графики;
- сложные составные индексы без реальной необходимости;
- таблицу AI-анализа, если сейчас фокус на watchlist и refresh;
- сложную нормализацию под разные типы инструментов.

### Практический фокус первого этапа
Сначала сделать так, чтобы стабильно работали:
- сохранение бумаг;
- чтение списка;
- refresh snapshot-ов;
- offline fallback.

---

## 14. Минимальный набор файлов для следующего этапа

Если идти по шагам, то сначала достаточно создать:

### База и entity
- `data/db/AppDatabase.kt`
- `data/db/entity/SavedSecurityEntity.kt`
- `data/db/entity/PriceSnapshotEntity.kt`

### DAO
- `data/db/dao/SavedSecurityDao.kt`
- `data/db/dao/PriceSnapshotDao.kt`

### Local data source
- `data/datasource/local/SecuritiesLocalDataSource.kt`

### Repository
- `data/repository/SecuritiesRepositoryImpl.kt`
- `domain/repository/SecuritiesRepository.kt`

### Domain model / use case
- `domain/model/SavedSecurity.kt`
- `domain/model/PriceSnapshot.kt`
- `domain/usecase/AddSecurityByIsinUseCase.kt`
- `domain/usecase/ObserveSavedSecuritiesUseCase.kt`

---

## 15. Краткий итог

Локальная БД в `MOEX Monitor` — это не просто технический storage, а фундамент пользовательского сценария.

### Основная идея
- `RemoteDataSource` умеет получить данные из `MOEX`;
- `Room` хранит watchlist и последние snapshot-ы;
- `DAO` даёт низкоуровневый доступ к таблицам;
- `LocalDataSource` оборачивает `DAO`;
- `Repository` скрывает, откуда взяты данные и как они синхронизируются.

### Для MVP достаточно
- `SavedSecurityEntity`
- `PriceSnapshotEntity`
- `SavedSecurityDao`
- `PriceSnapshotDao`
- `SecuritiesRepository`

Этого достаточно, чтобы перейти от тестовых сетевых вызовов к первому реальному рабочему сценарию приложения.


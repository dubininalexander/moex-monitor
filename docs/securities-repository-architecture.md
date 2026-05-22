# Архитектура `SecuritiesRepository`

## Цель документа
Этот документ фиксирует архитектурную роль `SecuritiesRepository` в проекте `MOEX Monitor`, его место в слоях приложения, зависимости, основные сценарии и рекомендуемый публичный API. Документ нужен как опорная схема перед реализацией repository-слоя.

---

## 1. Зачем нужен `SecuritiesRepository`

После появления:
- `MoexRemoteDataSource` для работы с `MOEX ISS API`;
- `SecuritiesLocalDataSource` для работы с `SavedSecurityDao`;
- `PriceSnapshotLocalDataSource` для работы с `PriceSnapshotDao`;

следующий логичный слой — это `Repository`, который связывает remote и local источники данных в единый предметный API для приложения.

### Главная идея
`SecuritiesRepository` должен скрывать от верхних слоёв:
- откуда взяты данные: из сети или локальной БД;
- как выполняется разрешение бумаги по `ISIN`;
- как сохраняются и обновляются snapshot-ы;
- как организован fallback на локальные данные;
- как объединяются данные из нескольких таблиц.

Верхний слой должен работать не с DAO и не с `MoexRemoteDataSource`, а с понятными операциями уровня приложения.

---

## 2. Место в архитектуре

Рекомендуемая цепочка зависимостей:

```text
UI -> ViewModel -> UseCase -> SecuritiesRepository ->
    ├── MoexRemoteDataSource
    ├── SecuritiesLocalDataSource
    └── PriceSnapshotLocalDataSource
```

### Что это означает
- `UI` и `ViewModel` не знают про `Room` и `Retrofit`.
- `UseCase` не знает, из какого источника пришли данные.
- `Repository` знает, когда использовать local, когда remote и как склеить результат.

---

## 3. Что должно находиться в repository, а что нет

## 3.1. Что должно быть в `SecuritiesRepository`

### orchestration-логика
- получение данных из local и remote;
- определение последовательности действий;
- сохранение remote результата в local БД;
- fallback на cached данные;
- подготовка моделей для domain/use case слоя.

### предметные правила
- недопущение дубликатов бумаг в watchlist;
- ограничение количества бумаг до 50;
- первичное сохранение бумаги после успешного resolve по `ISIN`;
- сохранение последнего snapshot-а после успешного обновления;
- выбор стратегии refresh для одной бумаги и для всех бумаг.

### error mapping
- преобразование низкоуровневых ошибок из DAO/remote в понятный `AppResult` или domain-ошибки.

---

## 3.2. Что НЕ должно быть в `SecuritiesRepository`

### UI-логика
- форматирование цен, процентов, дат;
- выбор цвета карточки;
- формирование Compose state.

### низкоуровневый SQL
- сами SQL-запросы должны жить в DAO.

### низкоуровневые детали HTTP
- query/path params, `ResponseBody`, JSON parsing должны жить в `MoexRemoteDataSource` и moex mapper-ах.

---

## 4. Зависимости `SecuritiesRepository`

Рекомендуемый набор зависимостей:

```text
SecuritiesRepositoryImpl(
    moexRemoteDataSource,
    securitiesLocalDataSource,
    priceSnapshotLocalDataSource,
)
```

### 4.1. `MoexRemoteDataSource`
Используется для:
- разрешения бумаги по `ISIN`;
- получения актуальной информации по бумаге из `MOEX`;
- получения unified current info через `getStockInfoByIsin(...)`.

### 4.2. `SecuritiesLocalDataSource`
Используется для:
- чтения сохранённых бумаг;
- поиска по `isin` и `id`;
- вставки новой бумаги;
- обновления метаданных бумаги;
- удаления бумаги.

### 4.3. `PriceSnapshotLocalDataSource`
Используется для:
- сохранения snapshot-а;
- получения последнего snapshot-а по бумаге;
- чтения всех snapshot-ов;
- удаления snapshot-ов при необходимости.

---

## 5. Где располагать интерфейс и реализацию

### Рекомендуемо

```text
app/src/main/java/com/moexmonitor/app/
├── domain/
│   └── repository/
│       └── SecuritiesRepository.kt
└── data/
    └── repository/
        └── SecuritiesRepositoryImpl.kt
```

### Почему так
- верхние слои зависят от интерфейса, а не от конкретной реализации;
- реализация остаётся в data-слое, где ей и место.

Если хотите пока двигаться быстрее, можно временно начать только с `SecuritiesRepositoryImpl`, но в долгую интерфейс лучше всё-таки завести.

---

## 6. Какие модели должен возвращать repository

Repository не обязан возвращать `Entity` и не должен возвращать `ResponseBody`/DTO.

### Лучше возвращать
- domain-модели;
- или хотя бы models уровня приложения.

### На первом этапе допустимо
если repository возвращает уже существующие модели, но желательно постепенно прийти к domain-моделям, например:
- `SavedSecurity`
- `PriceSnapshot`
- `SecurityListItem`
- `SecurityDetails`

---

## 7. Первые методы `SecuritiesRepository`

Ниже — рекомендуемый минимальный публичный API для первого этапа.

## 7.1. `addSecurityByIsin(isin)`

### Задача
Добавить бумагу пользователя в локальный список.

### Что делает внутри
1. Проверяет количество уже сохранённых бумаг.
2. Проверяет, нет ли бумаги с таким `ISIN` в БД.
3. Вызывает remote resolve/current info.
4. Сохраняет `SavedSecurityEntity`.
5. При наличии current info сохраняет первый `PriceSnapshotEntity`.
6. Возвращает результат операции.

### Почему это важно
Это первый полноценный пользовательский сценарий приложения.

---

## 7.2. `getSavedSecurities()`

### Задача
Вернуть все бумаги, которые пользователь сохранил в watchlist.

### Что делает внутри
- читает данные из `SecuritiesLocalDataSource`;
- при необходимости маппит в domain-модели.

### В будущем
может быть заменён на `observeSavedSecurities()` через `Flow`.

---

## 7.3. `getSecurityByIsin(isin)`

### Задача
Получить одну сохранённую бумагу из локальной БД.

### Что делает внутри
- обращается к local source;
- возвращает entity/domain модель или `null`/ошибку.

---

## 7.4. `removeSecurity(isin)` или `removeSecurity(id)`

### Задача
Удалить бумагу из watchlist.

### Что делает внутри
1. Находит сохранённую бумагу.
2. Удаляет её.
3. При необходимости удаляет связанные snapshot-ы.

### Решение
Для текущей схемы с `ForeignKey(onDelete = CASCADE)` удаление snapshot-ов может происходить автоматически при удалении самой бумаги, если связь построена через `securityId`.

---

## 7.5. `refreshSecurity(isin)`

### Задача
Обновить актуальные рыночные данные по одной бумаге.

### Что делает внутри
1. Берёт сохранённую бумагу из local БД.
2. Использует её `secid`, `market`, `effectiveBoardId`.
3. Вызывает remote current info.
4. Сохраняет новый snapshot.
5. Возвращает свежие данные или результат обновления.

### Важно
После первого resolve лучше уже не искать бумагу заново по `ISIN` при каждом refresh, а использовать сохранённые идентификаторы.

---

## 7.6. `refreshAllSecurities()`

### Задача
Обновить все бумаги из watchlist.

### Что делает внутри
1. Читает все сохранённые бумаги из local БД.
2. Для каждой вызывает remote update по уже известным идентификаторам.
3. Сохраняет snapshot-ы.
4. Возвращает aggregated result.

### Важно
Этот метод станет основой для:
- ручного refresh;
- автообновления каждые 10 секунд.

---

## 8. Рекомендуемые сценарии работы repository

## 8.1. Сценарий: добавление бумаги по `ISIN`

```text
UI -> AddSecurityByIsinUseCase -> SecuritiesRepository.addSecurityByIsin(isin)
    -> local.getSecuritiesCount()
    -> local.getSecurityByIsin(isin)
    -> remote.getStockInfoByIsin(isin)
    -> save SavedSecurityEntity
    -> save initial PriceSnapshotEntity
    -> return success/error
```

---

## 8.2. Сценарий: показ списка бумаг

```text
UI -> ObserveSavedSecuritiesUseCase -> SecuritiesRepository.getSavedSecurities()
    -> local.getAllStocks()
    -> for each security: local.getLatestSnapshot(...)
    -> map to list items
    -> return result
```

На первом этапе это может быть простой список. Позже лучше перейти на `Flow` и relation/query с объединением таблиц.

---

## 8.3. Сценарий: обновление одной бумаги

```text
UI -> RefreshSecurityUseCase -> SecuritiesRepository.refreshSecurity(isin)
    -> local.getSecurityByIsin(isin)
    -> remote current info by saved secid/board/market
    -> local.insertNewPriceSnapshot(...)
    -> return updated result
```

---

## 8.4. Сценарий: offline fallback

```text
UI -> SecuritiesRepository.getSecurityDetails(isin)
    -> try remote refresh
    -> if remote failed: read local saved security + latest snapshot
    -> return cached result
```

---

## 9. Threading responsibility

### Кто запускает coroutine
- `ViewModel` или `UseCase`.

### Кто отвечает за выполнение IO
- `Repository` и/или нижележащие data sources.

### Практическая рекомендация
Если `MoexRemoteDataSource` уже сам уводит heavy работу на `Dispatchers.IO`, repository можно держать тонким. Если local+remote orchestration и mapping становятся тяжёлыми, repository тоже может отвечать за dispatcher policy.

Главное — верхний слой не должен знать, какой именно вызов надо оборачивать в `Dispatchers.IO`.

---

## 10. Error strategy

На первом этапе достаточно использовать уже существующий `AppResult`.

### Repository должен уметь различать
- ошибка валидации (`ISIN` пустой или неверный формат);
- бумага уже существует;
- превышен лимит 50 бумаг;
- удалённый API недоступен;
- бумага не найдена в `MOEX`;
- локальная БД недоступна;
- cached данные отсутствуют.

### Практический вариант
Пока можно возвращать:
- `AppResult.Success(data)`
- `AppResult.Error(message, cause)`

Позже можно ввести более точную типизацию ошибок.

---

## 11. Что НЕ стоит делать на первом этапе repository

Пока не нужно:
- делать слишком много мелких repository-классов;
- пытаться сразу построить полный offline-first engine;
- вводить сложный merge local/remote history;
- добавлять AI-анализ в тот же repository;
- смешивать сюда настройки фильтра и preferences.

На первом этапе `SecuritiesRepository` должен покрывать только сценарии сохранения и обновления бумаг.

---

## 12. Рекомендуемый порядок реализации

### Шаг 1
Создать интерфейс `SecuritiesRepository`.

### Шаг 2
Создать `SecuritiesRepositoryImpl`.

### Шаг 3
Реализовать:
- `addSecurityByIsin(...)`
- `getSavedSecurities()`
- `removeSecurity(...)`

### Шаг 4
Реализовать:
- `refreshSecurity(...)`
- `refreshAllSecurities()`

### Шаг 5
Добавить маппинг entity -> domain model.

### Шаг 6
Подключить repository к первому use case.

---

## 13. Минимально достаточный первый контракт

Если нужен совсем стартовый вариант, можно начать даже с такого набора:

- `addSecurityByIsin(isin)`
- `getSavedSecurities()`
- `refreshAllSecurities()`
- `removeSecurity(isin)`

Этого уже достаточно, чтобы собрать первый watchlist flow.

---

## 14. Итог

`SecuritiesRepository` — это центральный слой, который превращает:
- `MOEX remote data source`
- и локальную `Room`-БД

в единый API предметного уровня для приложения.

Главный смысл repository в проекте `MOEX Monitor`:
- скрыть источник данных;
- сохранить результат remote resolve в локальную БД;
- обслуживать watchlist;
- обеспечить refresh и offline fallback;
- дать верхним слоям простой и понятный интерфейс.


# Архитектура `Hilt` в проекте `MOEX Monitor`

## Цель документа
Этот документ описывает, как использовать `Hilt` в проекте `MOEX Monitor`: какие зависимости через него инжектить, где размещать модули, как организовать граф зависимостей и в каком порядке внедрять DI без лишнего переусложнения.

Документ опирается на уже существующую структуру проекта:
- `MoexRemoteDataSource`
- `Room` (`AppDatabase`, `Dao`, `Entity`)
- local data source
- `SecurityRepository`
- будущий слой `usecase`

---

## 1. Зачем `Hilt` нужен именно в этом проекте

На раннем этапе зависимости можно собирать вручную:
- создать `Room.databaseBuilder(...)`
- получить `Dao`
- создать local data source
- создать repository
- передать всё в `Activity`

Но в `MOEX Monitor` проект уже дорос до точки, где ручная сборка начинает мешать.

### Уже есть несколько уровней зависимостей
- `AppDatabase`
- `SavedSecurityDao`
- `PriceSnapshotDao`
- `SecuritiesLocalDataSource`
- `PriceSnapshotLocalDataSource`
- `MoexRemoteDataSource`
- `SecurityRepositoryImpl`
- будущие `UseCase`
- будущие `ViewModel`

### Главная польза `Hilt`
`Hilt` позволяет:
- убрать ручную сборку зависимостей из `Activity`;
- централизовать создание `Room`, `Dao`, repository и use case;
- сделать зависимости явными через конструкторы;
- упростить тестирование и замену реализаций;
- подготовить проект к `ViewModel`-слою.

---

## 2. Место `Hilt` в архитектуре

`Hilt` — это не отдельный слой бизнес-логики, а инфраструктурный механизм доставки зависимостей между слоями.

### Архитектурная схема

```text
UI (Activity / ViewModel)
    -> UseCase
        -> Repository
            -> LocalDataSource / RemoteDataSource
                -> Room / MoexApi
```

`Hilt` проходит через все эти слои и отвечает только за:
- создание объектов;
- lifecycle этих объектов;
- правильную доставку зависимостей в конструкторы.

---

## 3. Что в проекте лучше инжектить через `Hilt`

## 3.1. `Application`
Нужен `Application` класс с:
- `@HiltAndroidApp`

Это точка входа `Hilt` в приложение.

В вашем проекте это:
- `MoexMonitorApplication`

И он должен быть прописан в `AndroidManifest.xml`.

---

## 3.2. Android entry points
На первом этапе это:
- `MainActivity` с `@AndroidEntryPoint`

Позже:
- `ViewModel` с `@HiltViewModel`
- `Fragment`, если появятся
- другие Android-компоненты при необходимости

---

## 3.3. `Room`
Через `Hilt` логично инжектить:
- `AppDatabase`
- `SavedSecurityDao`
- `PriceSnapshotDao`

### Почему
Это singleton/infra зависимости, которые не должны создаваться вручную в `Activity`.

---

## 3.4. local data source
Через `Hilt` логично создавать:
- `SecuritiesLocalDataSource`
- `PriceSnapshotLocalDataSource`

### Почему
Они зависят от `Dao` и являются типичными data-layer зависимостями, хорошо подходящими под constructor injection.

---

## 3.5. remote data source
В текущем проекте `MoexRemoteDataSource` сделан как `object`.

### Практический вывод
Пока можно оставить его как есть и не инжектить через `Hilt`.

Но в долгую лучше перевести его в обычный класс и инжектить так же, как остальные data source.

### Почему это лучше потом
- единый стиль зависимостей;
- лучше тестируемость;
- отсутствие глобального singleton-style объекта;
- проще подменять реализацию.

---

## 3.6. Repository
Через `Hilt` нужно инжектить:
- `SecurityRepositoryImpl`

А верхним слоям отдавать интерфейс:
- `SecurityRepository`

### Какой паттерн здесь нужен
`@Binds` или `@Provides` binding:

```text
SecurityRepository <- SecurityRepositoryImpl
```

---

## 3.7. UseCase
Как только начнёте писать use case-классы, их очень удобно строить через constructor injection.

Например:
- `AddSecurityByIsinUseCase(repository)`
- `GetSavedSecuritiesUseCase(repository)`
- `RefreshSecurityUseCase(repository)`

### Почему
UseCase-слой обычно как раз и выигрывает больше всего от `Hilt`, потому что без него придётся вручную собирать цепочку:
- repository
- затем use case
- затем `ViewModel`

---

## 3.8. ViewModel
Когда появится `ViewModel`, её тоже лучше сразу строить через `Hilt`:
- `@HiltViewModel`
- constructor injection use case-ов

Это даст чистую схему:

```text
ViewModel <- UseCase <- Repository <- DataSources <- DB/API
```

---

## 4. Что пока НЕ обязательно инжектить через `Hilt`

На текущем этапе не обязательно через `Hilt` оформлять:
- все mapper-ы как отдельные DI-объекты;
- все utility-классы;
- простые `object`-helper-ы без состояния.

Например:
- `ShareResponseResultToSavedSecurityEntityMapper`
- `BondResponseResultToSavedSecurityEntityMapper`
- `SavedSecurityEntityToSavedSecurityMapper`

могут спокойно оставаться `object`, если в них нет состояния.

---

## 5. Рекомендуемая структура файлов для `Hilt`

### В проекте имеет смысл завести папку

```text
app/src/main/java/com/moexmonitor/app/di/
```

И внутри держать модули.

---

## 5.1. `DatabaseModule`

Рекомендуемая ответственность:
- `provideDatabase(...)`
- `provideSavedSecurityDao(...)`
- `providePriceSnapshotDao(...)`

### Что должно поставляться из модуля
- singleton `AppDatabase`
- DAO из него

---

## 5.2. `DataSourceModule`

Рекомендуемая ответственность:
- `provideSecuritiesLocalDataSource(...)`
- `providePriceSnapshotLocalDataSource(...)`
- позже, при необходимости, `provideMoexRemoteDataSource(...)`

### Что важно
Если `MoexRemoteDataSource` остаётся `object`, отдельный provider не обязателен.

---

## 5.3. `RepositoryModule`

Рекомендуемая ответственность:
- связывать интерфейс и реализацию repository

То есть:
- `SecurityRepositoryImpl -> SecurityRepository`

### Это лучше делать через `@Binds`
Потому что repository — обычная зависимость с constructor injection.

---

## 5.4. `UseCaseModule` — опционально
Если use case-ы будут простыми классами с `@Inject constructor`, отдельный модуль может и не понадобиться.

Он пригодится, если:
- use case-ы требуют фабрик;
- нужны именованные зависимости;
- хотите централизовать wiring.

На первом этапе, скорее всего, не нужен.

---

## 6. Какие зависимости лучше делать `@Singleton`

## Да, `@Singleton` логичен для:
- `AppDatabase`
- `SecurityRepositoryImpl`
- local data source
- при желании remote data source

### Почему
Эти объекты:
- не должны плодиться без нужды;
- обслуживают всё приложение;
- логически являются shared services.

---

## 7. Constructor injection vs module providers

## 7.1. Constructor injection использовать там, где можно

Подходит для:
- `SecuritiesLocalDataSource`
- `PriceSnapshotLocalDataSource`
- `SecurityRepositoryImpl`
- use case-классов

### Почему
Это самый чистый способ объявления зависимостей.

---

## 7.2. `@Provides` использовать там, где нужен фабричный способ создания

Подходит для:
- `Room.databaseBuilder(...)`
- DAO из `AppDatabase`
- возможно `Retrofit` / `OkHttp`, когда начнёте инжектить сеть полностью через `Hilt`

---

## 7.3. `@Binds` использовать для интерфейсов

Подходит для:
- `SecurityRepository <- SecurityRepositoryImpl`

---

## 8. Рекомендуемая целевая схема зависимостей

```text
@HiltAndroidApp
MoexMonitorApplication

@AndroidEntryPoint
MainActivity / later ViewModel host

DatabaseModule
    -> AppDatabase
    -> SavedSecurityDao
    -> PriceSnapshotDao

DataSourceModule
    -> SecuritiesLocalDataSource
    -> PriceSnapshotLocalDataSource
    -> (optional) MoexRemoteDataSource

RepositoryModule
    -> SecurityRepositoryImpl bound as SecurityRepository

UseCases
    -> inject SecurityRepository

ViewModel
    -> inject UseCases
```

---

## 9. Поэтапный план внедрения `Hilt`

## Шаг 1. Включить `Hilt` инфраструктурно

Уже должно быть:
- plugin в Gradle;
- dependency `hilt-android`;
- compiler dependency;
- `@HiltAndroidApp`;
- `@AndroidEntryPoint`;
- `Application` в манифесте.

---

## Шаг 2. Завести `DatabaseModule`

Первый полезный модуль — именно `Room`.

### Это даст
возможность перестать создавать БД вручную в `Activity`.

---

## Шаг 3. Перевести local data source на constructor injection

То есть:
- `SecuritiesLocalDataSource(savedSecurityDao)`
- `PriceSnapshotLocalDataSource(priceSnapshotDao)`

создаются уже через `Hilt`, а не вручную.

---

## Шаг 4. Подключить repository через `Hilt`

Чтобы `Activity` / `ViewModel` больше не создавали:
- `SecurityRepositoryImpl(...)`

вручную.

---

## Шаг 5. Только потом активно писать use case-слой

На этом этапе use case-ы уже легко подключать через constructor injection.

---

## 10. Что не стоит делать сразу

Пока не нужно:
- тащить каждый mapper в DI-граф;
- делать слишком много Hilt-модулей;
- внедрять qualifiers без необходимости;
- смешивать test wiring и production wiring.

На старте достаточно:
- 2–3 модуля;
- constructor injection там, где можно;
- singleton для базовых app-level зависимостей.

---

## 11. Практические рекомендации именно для вашего проекта

## Сейчас уже логично перевести на `Hilt`

### В первую очередь:
1. `AppDatabase`
2. `SavedSecurityDao`
3. `PriceSnapshotDao`
4. `SecuritiesLocalDataSource`
5. `PriceSnapshotLocalDataSource`
6. `SecurityRepositoryImpl`

### Пока можно не трогать:
1. `MoexRemoteDataSource` как `object`
2. mapper-ы как `object`

### Следующим шагом:
3. use case-классы
4. `ViewModel`

---

## 12. Почему `Hilt` лучше внедрять до массового написания use case

Если use case-ы писать без DI, очень быстро появится ручная сборка:

```text
Activity
 -> build database
 -> get dao
 -> create local data source
 -> create repository
 -> create use case
 -> pass to viewmodel
```

Потом всё это всё равно придётся рефакторить.

### Поэтому лучший момент
После готового repository и до большого количества use case-ов — это как раз удачная точка для внедрения `Hilt`.

---

## 13. Итог

`Hilt` в `MOEX Monitor` нужен не ради моды, а потому что проект уже имеет устойчивую многослойную структуру, где ручная сборка зависимостей начинает мешать.

Главный смысл `Hilt` в вашем проекте:
- убрать ручное создание `Room`, DAO, local data source и repository;
- подготовить чистую основу для `usecase` и `ViewModel`;
- сохранить зависимости явными и тестируемыми.

### Самая практичная стратегия
- внедрить `Hilt` для `Room` + local data source + repository;
- use case-слой писать уже поверх готового DI;
- remote source и mapper-ы переводить на `Hilt` только там, где это реально даёт пользу.


# Архитектура `Hilt` в проекте `MOEX Monitor`

Документ описывает **текущее использование `Hilt` в кодовой базе**. Он заменяет старое описание поэтапного внедрения: DI уже интегрирован в приложение и покрывает основные слои `Room`, сеть, репозитории и `ViewModel`.

---

## 1. Роль `Hilt` в текущей архитектуре

`Hilt` используется как инфраструктурный слой для сборки зависимостей между:
- `Room`;
- Retrofit-клиентами для `MOEX` и `GigaChat`;
- local/remote data source;
- repository implementations;
- `@HiltViewModel`-классами.

Архитектурная цепочка выглядит так:

```text
Composable screen
    -> HiltViewModel
        -> UseCase
            -> Repository interface
                -> Repository implementation
                    -> DataSource / API / DAO
```

`Hilt` отвечает только за создание и связывание объектов. Бизнес-логика остаётся в `usecase`, `repository` и `ViewModel`.

---

## 2. Точки входа Hilt

### `MoexMonitorApplication`
Файл: `app/src/main/java/com/moexmonitor/app/MoexMonitorApplication.kt`

```kotlin
@HiltAndroidApp
class MoexMonitorApplication : Application()
```

Это корневая точка входа в DI-граф приложения.

### `MainActivity`
Файл: `app/src/main/java/com/moexmonitor/app/MainActivity.kt`

```kotlin
@AndroidEntryPoint
class MainActivity : ComponentActivity()
```

`MainActivity` не собирает зависимости вручную. Она только поднимает Compose-root.

### `@HiltViewModel`
В проекте уже используются Hilt ViewModel:
- `WatchlistViewModel`
- `AddScreenViewModel`
- `SecurityDetailsViewModel`

Каждая из них получает зависимости через constructor injection.

---

## 3. Актуальные Hilt-модули

Папка: `app/src/main/java/com/moexmonitor/app/di/`

### 3.1 `DatabaseModule`
Файл: `di/DatabaseModule.kt`

Провайдеры:
- `provideAppDatabase(...)`
- `provideSavedSecurityDao(...)`
- `providePriceSnapshotDao(...)`

Что создаётся:
- singleton `AppDatabase`;
- singleton `SavedSecurityDao`;
- singleton `PriceSnapshotDao`.

Особенности:
- база создаётся через `Room.databaseBuilder(...)`;
- имя файла БД сейчас задано строкой `"security_entities"`;
- модуль установлен в `SingletonComponent`.

### 3.2 `MoexApiModule`
Файл: `di/MoexApiModule.kt`

Провайдер:
- `provideMoexApiInterface()`

Что создаётся:
- singleton Retrofit API для `MOEX ISS`.

Текущие параметры:
- `BASE_URL = "https://iss.moex.com/"`
- `GsonConverterFactory`

### 3.3 `SecurityRepositoryModule`
Файл: `di/SecurityRepositoryModule.kt`

Binding:

```text
SecurityRepository <- SecurityRepositoryImpl
```

Используется `@Binds`, так как `SecurityRepositoryImpl` создаётся через constructor injection.

### 3.4 `GigaChatNetworkModule`
Файл: `di/GigaChatNetworkModule.kt`

Провайдеры:
- `provideGigaChatOkHttpClient()`
- `provideGigaChatApiService(client)`

Что создаётся:
- singleton `OkHttpClient`;
- singleton Retrofit API для `GigaChat`.

Текущие параметры:
- `GIGACHAT_BASE_URL = "https://gigachat.devices.sberbank.ru/"`
- timeout по 30 секунд.

### 3.5 `GigaChatModule`
Файл: `di/GigaChatModule.kt`

Bindings:

```text
GigaChatInterface <- GigaChatInterfaceImpl
GigaChatRepository <- GigaChatRepositoryImpl
```

Это разделяет:
- сетевой интерфейс/адаптер GigaChat;
- repository-слой, который добавляет token cache и retry-логику.

---

## 4. Что Hilt создаёт через constructor injection

Помимо модулей, значительная часть графа собирается автоматически через `@Inject constructor`.

### Data sources
- `MoexRemoteDataSource`
- `SecuritiesLocalDataSource`
- `PriceSnapshotLocalDataSource`
- `GigaChatDataSource`

### Repository implementations
- `SecurityRepositoryImpl`
- `GigaChatRepositoryImpl`

### Use case-слой
Все текущие use case-классы создаются без отдельного `UseCaseModule`:
- `AddSecurityByIsinUseCase`
- `GetSavedSecuritiesUseCase`
- `GetSavedSecurityByIsinUseCase`
- `GetSecurityPriceChartUseCase`
- `ObserveSavedSecuritiesUseCase`
- `RefreshAllSecuritiesUseCase`
- `RefreshSecurityUseCase`
- `RemoveSecurityUseCase`
- `RequestAiAnalysisUseCase`
- `SmartRefreshSecuritiesUseCases`

Причина простая: у них обычные зависимости, и constructor injection полностью достаточен.

---

## 5. Актуальный граф зависимостей

### 5.1 Watchlist flow

```text
WatchlistScreen
    -> WatchlistViewModel
        -> ObserveSavedSecuritiesUseCase
        -> RemoveSecurityUseCase
        -> SmartRefreshSecuritiesUseCases
            -> SecurityRepository
                -> SecurityRepositoryImpl
                    -> MoexRemoteDataSource
                    -> SecuritiesLocalDataSource
                    -> PriceSnapshotLocalDataSource
```

### 5.2 Add screen flow

```text
AddSecurityScreen
    -> AddScreenViewModel
        -> AddSecurityByIsinUseCase
            -> SecurityRepository
                -> SecurityRepositoryImpl
```

### 5.3 Security details flow

```text
SecurityDetailsScreen
    -> SecurityDetailsViewModel
        -> GetSavedSecurityByIsinUseCase
        -> GetSecurityPriceChartUseCase
        -> RefreshSecurityUseCase
            -> SecurityRepository
        -> RequestAiAnalysisUseCase
            -> GigaChatRepository
                -> GigaChatRepositoryImpl
                    -> GigaChatDataSource
                    -> GigaChatApiService
```

---

## 6. Почему структура модулей именно такая

### Через `@Provides`
Сейчас через `@Provides` создаются зависимости, требующие фабричного создания:
- `AppDatabase`
- DAO из `AppDatabase`
- Retrofit API clients
- `OkHttpClient`

### Через `@Binds`
Через `@Binds` оформлены interface-to-implementation связи:
- `SecurityRepository <- SecurityRepositoryImpl`
- `GigaChatInterface <- GigaChatInterfaceImpl`
- `GigaChatRepository <- GigaChatRepositoryImpl`

### Через constructor injection
Так создаются обычные классы без специальных фабрик:
- data source;
- use case;
- `ViewModel`.

---

## 7. Scope и жизненный цикл

### `@Singleton`
Singleton-область сейчас уместно используется для:
- `AppDatabase`
- DAO
- `MoexApiInterface`
- `OkHttpClient`
- `GigaChatApiService`
- `SecurityRepositoryImpl`
- `GigaChatRepositoryImpl`
- data source, помеченных `@Singleton`

Это соответствует их роли shared infrastructure / shared data services.

### Без явного scope
Use case-классы и `ViewModel` не объявлены singleton, что корректно:
- use case лёгкие и без собственного состояния;
- lifecycle `ViewModel` должен управляться Android/Hilt.

---

## 8. Что важно про текущее состояние

### Уже хорошо оформлено
- нет ручной сборки зависимостей в `Activity`;
- repository инжектятся как интерфейсы;
- `Room`, DAO и сети централизованы в `di/`;
- use case-слой не требует отдельного модуля;
- все основные экраны работают через `@HiltViewModel`.

### Чего сейчас нет
- отдельных qualifier-ов для разных `OkHttpClient`/`Retrofit`, кроме логического разнесения по модулям;
- test-specific production/test module split внутри `docs`-описания;
- модулей для `Dispatchers`;
- отдельного `UseCaseModule`.

Это нормально для текущего размера приложения.

---

## 9. Практические правила для дальнейших изменений

1. **Новые repository интерфейсы** добавлять через `@Binds`, если реализация уже имеет `@Inject constructor`.
2. **Новые Retrofit/Room factory-зависимости** создавать через `@Provides`.
3. **Новые use case-классы** по умолчанию оставлять на constructor injection без отдельного модуля.
4. **UI-слой** не должен напрямую получать DAO, API service или implementation-репозитории.
5. Если появятся несколько экземпляров одного типа (`Retrofit`, `OkHttpClient`, `CoroutineDispatcher`) — тогда вводить qualifier-ы осознанно, а не заранее.

---

## 10. Итог

DI-архитектура проекта уже находится в рабочем состоянии и строится по понятной схеме:

```text
Hilt modules -> infrastructure objects
constructor injection -> app services and use cases
@HiltViewModel -> screen-level orchestration
```

Практически это означает следующее:
- `MainActivity` и Compose-экраны не знают, как собирать зависимости;
- `ViewModel` получает готовые use case;
- use case получает интерфейсы репозиториев;
- реализации репозиториев получают data source и API/DAO через Hilt.

Именно это соответствует текущему коду `MOEX Monitor`.

# Архитектура приложения

В проекте используется **Clean Architecture** и **MVI** на Jetpack Compose. Код разбит на Gradle-модули: общие компоненты лежат в `core`-модулях, каждая фича - в своём `feature`-модуле.
Правила именования и работы с общими файлами описаны в [CONTRIBUTING.md](../CONTRIBUTING.md).
Авторизация, сессия и сеть описаны в [auth.md](auth.md).

> Модули `:core:auth`, `:core:network`, `:feature:auth` и всё, что помечено «Epic 5», - целевое состояние: появляется по ходу Epic 5. Пометки снимаются при финальной сверке документации с кодом.

## 1. Модули

```text
:app                  - Application, RootActivity, NavHost, сборка Koin-модулей
:core:designsystem    - тема, цвета, типографика, Dimens, общие компоненты, иконки, иллюстрации, общие строки
:core:model           - доменные модели
:core:database        - Room: AppDatabase, Entity, DAO
:core:datastore       - настройки (тема, онбординг): DataStore, SettingsRepository, SettingsInteractor
:core:common          - утилиты и расширения без Android UI
:core:auth            - Epic 5: токены и сессия, refresh, проверка токена, Retrofit-интерфейсы и DTO авторизации
:core:network         - Epic 5: Json, OkHttp и Retrofit (базовый и авторизованный), AuthInterceptor, логирование
:feature:onboarding   - экран приветствия
:feature:auth         - Epic 5: экраны авторизации, регистрации и восстановления пароля
:feature:lists        - экран списков
:feature:products     - экран товаров
build-logic/          - convention plugins
```

Пакет модуля: `ru.practicum.android.shoppinglist.<путь модуля>`, например `ru.practicum.android.shoppinglist.feature.lists`, `ru.practicum.android.shoppinglist.core.database`.

### Правила размещения в `core`

- В `core` размещаются только компоненты, нужные нескольким модулям.
- Если компонент нужен только одной фиче, он остаётся в этой фиче.
- `core` не зависит от `feature`.
- `:core:model` - чистый Kotlin, без Android-зависимостей и аннотаций Room / serialization.
- `:core:common` - только технические утилиты, без бизнес-логики и ресурсов.
- Всё, что работает со строками и ресурсами (например, форматирование количества «10 шт»), - в `:core:designsystem`.
- Настройки нужны `:app` (тема, стартовый экран), онбордингу и экрану списков, поэтому `SettingsRepository` и `SettingsInteractor` лежат в `:core:datastore`.
- Epic 5: сессия нужна `:app` (старт, выход, истечение), `:core:network` (токен в запросах) и `:feature:auth`, поэтому хранилище токенов, `AuthSessionInteractor`, `AuthManager` и `SessionChecker` лежат в `:core:auth`. Репозиторий и интерактор экранов (`AuthRepository`, `AuthInteractor`) нужны только фиче и лежат в `:feature:auth`.
- Epic 5: `UserDataCleaner` очищает таблицы Room при выходе, поэтому лежит в `:core:database`.

## 2. Зависимости между модулями

```text
:app -> :feature:* -> :core:*
```

Зависимости между `core`-модулями (Epic 5):

```text
:core:network  -> :core:auth
:core:auth     -> :core:datastore, :core:database, :core:model, :core:common
:feature:auth  -> :core:auth, :core:designsystem, :core:model
:app           -> :core:auth, :core:network, :feature:auth
```

- `feature` зависят только от `core`.
- `feature` не зависят друг от друга. Переходы между фичами собираются в `:app`.
- Фича работает с данными другой фичи только через `core`: например, копирование списка вместе с товарами использует `ProductDao` из `:core:database`.
- Циклические зависимости запрещены.
- `:core:auth` не зависит от `:core:network`: в `:core:auth` - Retrofit-интерфейсы и квалификаторы Koin, клиенты создаёт `:core:network`.
- Фичи не зависят от `:core:auth`, кроме `:feature:auth`. Выход из аккаунта на экране списков - колбэк в `:app`.

## 3. Структура feature-модуля

```text
feature/<name>/
    data/
        repository/       - реализации репозиториев
        mapper/           - Entity <-> domain
    domain/
        repository/       - интерфейсы репозиториев
        interactor/       - интерфейс интерактора и реализация
    presentation/
        <Screen>ViewModel.kt
        <Screen>UiState.kt
        <Screen>Intent.kt
        <Screen>Event.kt
    ui/
        <Screen>Screen.kt
        components/       - composable, нужные только этой фиче
    navigation/
        <Name>Navigation.kt - маршрут и NavGraphBuilder-расширение
    di/
        <name>Module.kt
```

Дополнительные папки создаются по мере необходимости.

## 4. Правила работы со слоями

### Data

- Реализует интерфейсы из `domain/repository`.
- Работает с DAO из `:core:database` и DataStore из `:core:datastore`, маппит Entity в доменные модели.
- `suspend` - для разовых операций, `Flow` - для наблюдения за данными.
- Репозиторий сам переключает Dispatcher, тяжёлые операции не выполняются на Main.

### Domain

- Интерактор: интерфейс `<Feature>Interactor` и реализация `<Feature>InteractorImpl`.
- Не зависит от `data`, `presentation`, Android SDK, Room и DataStore.
- Бизнес-правила (пустое имя не сохраняется, позиции после удаления пересчитываются, имя копии «(Копия)») живут здесь, а не во ViewModel.

### Presentation (MVI)

- На экран: `UiState`, `Intent`, ViewModel.
- ViewModel хранит состояние в `StateFlow<UiState>` с явным начальным состоянием `Loading`. Экраны-формы, которым нечего загружать (авторизация, регистрация, восстановление пароля), начинают с состояния пустой формы.
- UI передаёт действия через единую точку `onIntent(intent)`.
- Одноразовые события (закрыть форму, показать сообщение) - через `Channel` -> `receiveAsFlow()`, собираются в `LaunchedEffect`.
- UI собирает состояние через `collectAsStateWithLifecycle()`.
- ViewModel обращается к данным только через интерактор.

### UI

- Composable экрана получает `UiState` и `onIntent`, сам ViewModel не создаёт глубже экрана.
- UI не обращается к Room, DataStore и репозиториям.
- Для каждого экрана - Preview в светлой и тёмной теме.

## 5. Поворот экрана

- Состояние экрана живёт во ViewModel и переживает поворот.
- Ввод в полях формы и открытые диалоги - через `SavedStateHandle` или `rememberSaveable`.
- Back stack хранится в `NavHost` и не сбрасывается.

## 6. Навигация

Используется Navigation Compose с type-safe маршрутами на `kotlinx.serialization`.

- Маршруты: `OnboardingRoute`, `ListsRoute`, `ProductsRoute(listId: Long)`; Epic 5: `AuthRoute`, `RegistrationRoute`, `RecoveryRoute`.
- Каждая фича отдаёт маршрут и `NavGraphBuilder`-расширение, переходы наружу - колбэками (`onListClick(listId)`).
- `NavHost` в `:app` связывает фичи и выбирает стартовый экран по флагу онбординга; в Epic 5 - по флагу онбординга и сессии: `OnboardingRoute` → `AuthRoute` (нет сессии) / `ListsRoute` (сессия есть). Карта переходов - в [auth.md](auth.md#9-старт-и-навигация).
- Изменения сессии после старта не пересоздают `NavHost`: выход и истечение сессии переводят на `AuthRoute` с очисткой back stack.
- В маршрут передаём только id, данные экран читает из БД.

## 7. Внедрение зависимостей (Koin)

- У каждого модуля свой Koin-модуль в пакете `di`.
- ViewModel - `viewModel {}`, Repository и Interactor - `single {}` или `factory {}`.
- Все модули подключаются в `startKoin` в `:app`, список заполняется в Epic 0 и дополняется в Epic 5.
- Epic 5: `networkModule` создаёт базовый и авторизованный Retrofit с квалификаторами `AuthQualifiers.baseRetrofit` / `authorizedRetrofit` из `:core:auth`; `authCoreModule` привязывает к ним `AuthApiService` и `AuthCheckApiService`. DataStore авторизации регистрируется с квалификатором `AuthQualifiers.authDataStore`, потому что `datastoreModule` уже отдаёт `DataStore<Preferences>` без квалификатора.

```kotlin
startKoin {
    androidContext(this@ShoppingListApplication)
    modules(
        appModule,
        databaseModule,
        datastoreModule,
        authCoreModule,   // Epic 5
        networkModule,    // Epic 5
        onboardingModule,
        authModule,       // Epic 5
        listsModule,
        productsModule,
    )
}
```

## 8. Тесты

- Юнит-тесты интеракторов и ViewModel входят в критерии задач.
- Инструменты: JUnit, `kotlinx-coroutines-test`, Turbine.
- Вместо моков - фейковые реализации репозиториев и интеракторов.
- Epic 5: сетевой слой тестируется через MockWebServer (пути, заголовки, JSON, refresh); `UserDataCleanerImpl` - на in-memory Room, в тестах сессии - фейковый `UserDataCleaner`.

## 9. Правила изменения

- Каждый разработчик меняет только модуль своей фичи.
- Изменения в `core`, общих контрактах, навигации и списке Koin-модулей - отдельным согласованным PR, который мёржится первым.

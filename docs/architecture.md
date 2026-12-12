# Архитектура приложения

В проекте используется **Clean Architecture** и **MVI** на Jetpack Compose. Код разбит на Gradle-модули: общие компоненты лежат в `core`-модулях, каждая фича - в своём `feature`-модуле.
Правила именования и работы с общими файлами описаны в [CONTRIBUTING.md](../CONTRIBUTING.md).

## 1. Модули

```text
:app                  - Application, RootActivity, NavHost, сборка Koin-модулей
:core:designsystem    - тема, цвета, типографика, Dimens, общие компоненты, иконки, иллюстрации, общие строки
:core:model           - доменные модели
:core:database        - Room: AppDatabase, Entity, DAO
:core:datastore       - настройки (тема, онбординг): DataStore, SettingsRepository, SettingsInteractor
:core:common          - утилиты и расширения без Android UI
:feature:onboarding   - экран приветствия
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

## 2. Зависимости между модулями

```text
:app -> :feature:* -> :core:*
```

- `feature` зависят только от `core`.
- `feature` не зависят друг от друга. Переходы между фичами собираются в `:app`.
- Фича работает с данными другой фичи только через `core`: например, копирование списка вместе с товарами использует `ProductDao` из `:core:database`.
- Циклические зависимости запрещены.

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
- ViewModel хранит состояние в `StateFlow<UiState>` с явным начальным состоянием `Loading`.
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

- Маршруты: `Onboarding`, `Lists`, `Products(listId: Long)`.
- Каждая фича отдаёт маршрут и `NavGraphBuilder`-расширение, переходы наружу - колбэками (`onListClick(listId)`).
- `NavHost` в `:app` связывает фичи и выбирает стартовый экран по флагу онбординга.
- В маршрут передаём только id, данные экран читает из БД.

## 7. Внедрение зависимостей (Koin)

- У каждого модуля свой Koin-модуль в пакете `di`.
- ViewModel - `viewModel {}`, Repository и Interactor - `single {}` или `factory {}`.
- Все модули подключаются в `startKoin` в `:app`, список заполняется в Epic 0.

```kotlin
startKoin {
    androidContext(this@ShoppingListApplication)
    modules(
        databaseModule,
        datastoreModule,
        onboardingModule,
        listsModule,
        productsModule,
    )
}
```

## 8. Тесты

- Юнит-тесты интеракторов и ViewModel входят в критерии задач.
- Инструменты: JUnit, `kotlinx-coroutines-test`, Turbine.
- Вместо моков - фейковые реализации репозиториев и интеракторов.

## 9. Правила изменения

- Каждый разработчик меняет только модуль своей фичи.
- Изменения в `core`, общих контрактах, навигации и списке Koin-модулей - отдельным согласованным PR, который мёржится первым.

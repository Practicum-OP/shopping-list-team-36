# Правила разработки

- [Именование](#именование)
- [Работа с общими файлами](#работа-с-общими-файлами)
- [Ветки и pull request](#ветки-и-pull-request)
- [Оформление коммитов](#оформление-коммитов)

# Именование

Общее правило: следуем [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html). Имена пишем на английском, без транслита и без сокращений, кроме общепринятых (`id`, `ui`, `db`).

## Код

| Что | Стиль | Пример |
|---|---|---|
| Пакет | строчные буквы, без `_` | `ru.practicum.android.shoppinglist.feature.lists.domain` |
| Класс, интерфейс, object, enum | PascalCase | `ShoppingList`, `ListsInteractor` |
| Composable-функция | PascalCase, существительное | `ListCard`, `ListsScreen` |
| Функция, переменная, параметр | camelCase, функция начинается с глагола | `observeLists()`, `listId` |
| Boolean | camelCase с `is` / `has` / `should` | `isBought`, `hasProducts` |
| Константа (`const val`, значение в `companion object`) | UPPER_SNAKE_CASE | `SEARCH_DEBOUNCE_DELAY_MS` |
| Значение enum | UPPER_SNAKE_CASE | `ALPHABET`, `MANUAL` |
| Размер в Compose (`Dimens.kt`, `private val`) | camelCase | `paddingMedium`, `cardCornerRadius` |

Один публичный класс - один файл, имя файла совпадает с именем класса.

## Суффиксы по слоям

| Слой | Что | Шаблон имени | Пример |
|---|---|---|---|
| domain | Модель | без суффикса | `ShoppingList`, `Product`, `MeasureUnit` |
| domain | Интерфейс интерактора / реализация | `<Feature>Interactor` / `<Feature>InteractorImpl` | `ListsInteractor`, `ListsInteractorImpl` |
| domain | Интерфейс репозитория | `<Feature>Repository` | `ListsRepository` |
| data | Реализация репозитория | `<Feature>RepositoryImpl` | `ListsRepositoryImpl` |
| data | Room: таблица, DAO, база | `<Name>Entity`, `<Name>Dao`, `AppDatabase` | `ListEntity`, `ProductDao` |
| data | Маппер | функции-расширения `toDomain()` / `toEntity()` | `ListEntity.toDomain()` |
| presentation | ViewModel | `<Screen>ViewModel` | `ListsViewModel` |
| presentation | Состояние экрана | `<Screen>UiState` | `ListsUiState.Content` |
| presentation | Действие пользователя | `<Screen>Intent` (sealed interface) | `ListsIntent.CreateList` |
| presentation | Одноразовое событие | `<Screen>Event` (sealed interface) | `ProductsEvent.CloseForm` |
| ui | Composable экрана | `<Screen>Screen` | `ProductsScreen` |
| ui | Общий компонент | по смыслу, без суффикса | `ConfirmDialog`, `ProductRow` |
| ui | Preview | `<Name>Preview`, `private` | `ListCardPreview` |
| ui | Маршрут навигации | `<Name>Route` | `ListsRoute`, `ProductsRoute(listId)` |
| di | Koin-модуль | `<module>Module` | `listsModule`, `databaseModule` |

Приватное изменяемое состояние во ViewModel - с подчёркиванием, публичное - без: `private val _state` / `val state`.

## Ресурсы Android

Только строчные буквы, слова разделяем `_`, в начале - префикс типа ресурса.

| Ресурс | Шаблон | Пример |
|---|---|---|
| Иконка (`drawable`) | `ic_<name>_<size>` | `ic_search_24`, `ic_list_cart_24` |
| Картинка, иллюстрация (`drawable`) | `img_<name>_<size>` | `img_onboarding_328x223` |
| Строка | `<feature>_<meaning>`, общие - без префикса фичи | `lists_search_hint`, `products_empty`, `cancel` |

Размер иконки и картинки - в dp из макета: для квадратной одно число (`_24`), для остальных `<ширина>x<высота>` с латинской `x` (`_328x223`).

# Работа с общими файлами

Цель - не ловить merge-конфликты в каждом PR.

## Дизайн-система

Цвета, типографика, размеры, иконки, иллюстрации и общие компоненты делаются в Epic 0 и Epic 1 в модуле `:core:designsystem`.

Если чего-то не хватило:
1. Делаем отдельный маленький PR с коммитом `feat(design-system): ...`.
2. Мёржим его первым.
3. Второй участник сразу подтягивает `dev` в свою ветку.

## Строки

Строки лежат в `res/values/strings.xml` модуля, которому принадлежат, поэтому каждый правит только файл своей фичи.

| Модуль | Что в нём |
|---|---|
| `:core:designsystem` | общие строки: единицы измерения, «Отмена», «Удалить», общие диалоги |
| `:feature:onboarding` | экран приветствия |
| `:feature:lists` | экран списков, поиск, диалоги списков |
| `:feature:products` | экран товаров, форма товара, меню |
| `:feature:auth` | экраны авторизации, регистрации, восстановления пароля, ошибки авторизации |

Если строка нужна двум фичам, она переезжает в `:core:designsystem` отдельным PR.

## Размеры

Общие размеры - в `Dimens.kt` модуля `:core:designsystem`, пишется в Epic 0. Размер, нужный только одному экрану, кладём в `private val` в файле этого экрана.

## Навигация

Каждая фича сама описывает свой маршрут и `NavGraphBuilder`-расширение. `NavHost` в `:app` создаётся в Epic 0 и связывает фичи через колбэки. Новый экран или аргумент маршрута - через отдельный согласованный PR.

## Koin-модули

У каждого модуля свой Koin-модуль в пакете `di`: `databaseModule`, `datastoreModule`, `onboardingModule`, `listsModule`, `productsModule`; в Epic 5 - `authCoreModule`, `networkModule`, `authModule`. Каждый правит только модуль своей фичи.

Список модулей в `startKoin` заполняется целиком в Epic 0, в том числе пустыми модулями фич. Потом его меняем только отдельным согласованным PR.

## Core-модули

Изменения в `core`-модулях, которые нужны второй фиче (модели, DAO, интерфейсы), - отдельным маленьким PR, который мёржится первым.

# Ветки и pull request

- Ветки: `main` - релизы, `dev` - разработка, по умолчанию.
- Ветку создаём от `dev`, имя по шаблону `<type>/<номер задачи>-<кратко>`, где `type` - тип из [оформления коммитов](#типы-коммитов): `feat/7-create-list-dialog`, `docs/47-team-agreements`.
- PR открываем только в `dev`, в описании `Closes #<номер задачи>`. `main` обновляется из `dev` на релизе.
- PR мёржится после ревью напарника и зелёного CI.
- `dev` подтягиваем в свою ветку минимум раз в день и перед каждым PR.

# Оформление коммитов

В проекте используется формат **Conventional Commits**.

## Формат коммита

`type(scope): description`

- `type` - тип изменения.
- `scope` - область проекта, которую затрагивает изменение.
- `description` - краткое описание изменений.

## Типы коммитов

| Тип | Описание |
|---|---|
| `feat` | Добавление новой функциональности |
| `fix` | Исправление ошибок |
| `refactor` | Рефакторинг без изменения функциональности |
| `style` | Форматирование и стилистические изменения кода |
| `test` | Добавление и изменение тестов |
| `docs` | Изменение документации |
| `build` | Изменение конфигурации сборки и зависимостей |
| `chore` | Прочие технические изменения |

## Области проекта (scope)

- `lists` - экран списков
- `products` - экран товаров
- `onboarding` - экран приветствия
- `auth` - авторизация: экраны, сессия, токены
- `network` - сетевой слой
- `settings` - настройки (тема, онбординг)
- `navigation` - навигация
- `database` - база данных
- `datastore` - DataStore
- `di` - внедрение зависимостей
- `design-system` - дизайн-система
- `core` - общие утилиты и модели
- `app` - Application, RootActivity, манифест
- `gradle` - настройки Gradle и build-logic
- `ci` - GitHub Actions
- `git` - настройки Git

## Правила оформления

1. Использовать английский язык.
2. Писать описание строчными буквами.
3. Начинать описание с глагола: `add`, `fix`, `update`, `remove`, `implement`.
4. Не ставить точку в конце.
5. Формулировать описание кратко и понятно.
6. Один коммит должен содержать одно логически связанное изменение.

## Примеры

```text
feat(lists): add create list dialog
fix(products): keep position after edit
refactor(navigation): simplify routes
test(products): add viewmodel tests
docs(git): add commit conventions
build(gradle): add feature convention plugin
```

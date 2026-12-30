# Авторизация

> Целевое состояние Epic 5. Документ описывает, как будет устроена авторизация; по мере выполнения задач код должен ему соответствовать. В конце эпика документ сверяется с кодом.

Устройство модулей и общие правила слоёв - в [architecture.md](architecture.md). Здесь - контракт API, сессия, экраны и принятые решения.

## 1. Назначение и объём

Пользователь входит в приложение по email и паролю. Без сессии списки недоступны.

Входит в эпик:

- экраны авторизации, регистрации и восстановления пароля;
- хранение токенов и восстановление сессии после перезапуска;
- обновление access-токена по refresh-токену и проверка токена через `auth/check`;
- выход из аккаунта и истечение сессии с очисткой локальных данных;
- выбор стартового экрана с учётом онбординга и сессии.

Не входит:

- синхронизация списков с сервером: списки и товары остаются локальными в Room;
- привязка локальных данных к `user_id`;
- смена пароля в приложении: восстановление только отправляет запрос, письма на стенде не приходят;
- вход через соцсети и биометрию.

## 2. Контракт API

Сервер - учебный стенд, описание - [openapi.yaml](https://iliavoskoboinikov.github.io/auth-stand-docs/openapi.yaml), [Swagger UI](https://iliavoskoboinikov.github.io/auth-stand-docs/), [памятка](https://iliavoskoboinikov.github.io/auth-stand-docs/STUDENT.html).

Базовый URL (с завершающим `/`):

```text
https://faiwlkhyssrgofauzegs.supabase.co/functions/v1/
```

Пути пишем **без ведущего слеша**: `@POST("auth/login")`. Со слешем Retrofit отбросит `/functions/v1/`, запрос получит 401 от шлюза Supabase, и приложение покажет «Неверный email или пароль», хотя дело не в пароле.

| Ручка | Запрос | Успех | Ошибки |
|---|---|---|---|
| `POST auth/registration` | тело `{"email", "password"}` | `201` `access_token`, `refresh_token`, `user_id` | `400` `INVALID_BODY` / `INVALID_EMAIL` / `PASSWORD_TOO_SHORT` / `PASSWORD_TOO_LONG`; `409` `USER_EXISTS` |
| `POST auth/login` | тело `{"email", "password"}` | `200` `access_token`, `refresh_token`, `user_id` | `400` как у регистрации; `401` `INVALID_CREDENTIALS` |
| `POST auth/refresh` | тело `{"refresh_token"}` | `200` `access_token`, `refresh_token` (без `user_id`) | `400` `INVALID_BODY`; `401` `INVALID_REFRESH_TOKEN` |
| `GET auth/check` | заголовок `Authorization: Bearer <access_token>` | всегда `200` `{"is_valid": Boolean}` | - |
| `POST auth/recovery` | **заголовок** `email: <адрес>`, без тела | `200` `{}` | `400` `INVALID_EMAIL` |

Тело ошибки: `{"code": String, "message": String}`. Возможные `code`: `INVALID_EMAIL`, `PASSWORD_TOO_SHORT`, `PASSWORD_TOO_LONG`, `INVALID_BODY`, `USER_EXISTS`, `INVALID_CREDENTIALS`, `INVALID_REFRESH_TOKEN`, `NOT_FOUND`, `METHOD_NOT_ALLOWED`, `INTERNAL_ERROR`.

Особенности стенда, которые влияют на код:

- `user_id` - `Long`, `is_valid` - `Boolean`, токены - строки.
- Порядок проверок при регистрации: тело → email → длина пароля → занятость email. При входе длина пароля проверяется раньше учётных данных: пароль короче 7 символов даёт `400`, а не `401`.
- access-токен живёт 15 минут, refresh-токен - 30 дней с последнего обновления.
- В ответе `auth/refresh` нет `user_id`: храним его с момента входа.
- Старый refresh-токен ещё 60 секунд после обновления возвращает текущую пару: параллельные refresh не разлогинивают.
- `auth/check` на протухший, неизвестный или отсутствующий токен отвечает `200 {"is_valid": false}`, а не `401`.
- Каждый вход создаёт новую сессию, старые продолжают работать. Ручки выхода нет.
- Письма восстановления не отправляются; `auth/recovery` отвечает `200` на любой корректный email.
- Аккаунты не удаляются: для повторной регистрации нужен новый email, например `name+test2@gmail.com`.
- Заголовок `X-Debug-Access-Ttl` (5-900 секунд) у `auth/registration` и `auth/login` задаёт срок жизни всех access-токенов этой сессии. Нужен для проверки refresh без ожидания 15 минут.

## 3. Модули и зависимости

```text
:app ──> :feature:auth ──> :core:auth ──> :core:datastore
  │                             │    ──> :core:database
  │                             │    ──> :core:model, :core:common
  ├──> :core:network ──────────>┘
  └──> :core:auth
```

| Модуль | Что в нём |
|---|---|
| `:core:auth` | DTO, `AuthApiService`, `AuthCheckApiService`, хранилище токенов, `SessionState`, `AuthStateHolder`, `AuthSessionInteractor`, `AuthManager`, `TokenAuthenticator`, `SessionChecker`, квалификаторы Koin; `authCoreModule` |
| `:core:network` | `Json`, OkHttp и Retrofit (базовый и авторизованный), `AuthInterceptor`, логирование, debug-интерцептор `X-Debug-Access-Ttl`, разрешение `INTERNET` в манифесте; `networkModule` |
| `:feature:auth` | экраны авторизации, регистрации, восстановления; `AuthRepository`, `AuthInteractor`, валидатор полей, маршруты; `authModule` |
| `:core:database` | `UserDataCleaner` - очистка списков, товаров и имён товаров |

Правила:

- `:core:network` зависит от `:core:auth`, обратной зависимости нет. `:core:auth` описывает Retrofit-интерфейсы и квалификаторы, а `:core:network` создаёт клиенты.
- `:feature:auth` не ходит в Retrofit и OkHttp напрямую: только через `AuthApiService` и `AuthSessionInteractor` из `:core:auth`.
- `:feature:lists` и другие фичи не зависят от `:core:auth`. Выход и реакция на истечение сессии собираются в `:app` колбэками.

## 4. Хранение токенов и сессия

### Хранилище

Отдельный Preferences DataStore, файл `auth` (настройки остаются в файле `settings`).

| Ключ | Тип | Что |
|---|---|---|
| `access_token` | String | токен для `Authorization` |
| `refresh_token` | String | токен для `auth/refresh` |
| `user_id` | Long | id пользователя из ответа входа или регистрации |
| `auth_status` | String | служебный статус сессии (`authorized`), чтобы отличать «нет сессии» от «ещё не записали» |

- Пара токенов и `user_id` пишутся одним `edit`, `clear()` удаляет все ключи.
- При refresh меняется только пара токенов, `user_id` остаётся.
- В `datastoreModule` уже зарегистрирован `DataStore<Preferences>` без квалификатора, поэтому DataStore авторизации регистрируется с квалификатором `AuthQualifiers.authDataStore`.

### Состояние сессии

```kotlin
sealed interface SessionState {
    data object Unauthorized : SessionState
    data class Authorized(
        val accessToken: String,
        val refreshToken: String,
        val userId: Long,
    ) : SessionState
}

sealed interface AuthEvent {
    data class LoginSuccess(val tokens: AuthTokens, val userId: Long) : AuthEvent
    // expected - сессия, к которой относится событие: если она уже другая, событие ничего не меняет
    data class TokensRefreshed(val tokens: AuthTokens, val expected: SessionState.Authorized? = null) : AuthEvent
    data object Logout : AuthEvent
    data class SessionExpired(val expected: SessionState.Authorized? = null) : AuthEvent
}

data class AuthTokens(val accessToken: String, val refreshToken: String)
```

`AuthStateHolder` (внутренний класс `:core:auth`) - единственный источник правды о сессии:

- держит `StateFlow` сессии в памяти; DataStore - только для восстановления после перезапуска (memory-first);
- при старте один раз читает DataStore; `observeSession()` начинает эмитить только после этого, чтобы наружу не ушёл ложный `Unauthorized`;
- `currentSession()` синхронно возвращает текущее значение из памяти - его читают `AuthInterceptor` и `TokenAuthenticator` на потоке OkHttp;
- `sendEvent(event)` применяет события по одному под `Mutex`;
- fail-closed: если нет одного из токенов или `user_id`, сессия - `Unauthorized`;
- `TokensRefreshed`, `Logout` и `SessionExpired` без сессии ничего не меняют: поздний ответ refresh не возвращает сессию после выхода, а списки, созданные до появления авторизации, не удаляются;
- при выходе и истечении порядок такой: локальные данные → токены в DataStore → `Unauthorized` в памяти. Если очистка прервалась, сессия остаётся и выход можно повторить, чужие списки следующему пользователю не достанутся;
- если новые токены не записались на диск (`IOException`), сессия продолжает работать в памяти до перезапуска.

## 5. Контракты

Сигнатуры контрактов: сначала появляются как интерфейсы и модели, затем получают реализации. Имена и параметры можно уточнять в задачах, но тогда обновляем этот раздел в том же PR.

### API (`:core:auth`)

```kotlin
interface AuthApiService {
    @POST("auth/registration")
    suspend fun register(@Body body: CredentialsDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: CredentialsDto): AuthResponseDto

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequestDto): TokenPairDto

    @POST("auth/recovery")
    suspend fun recoverPassword(@Header("email") email: String)
}

interface AuthCheckApiService {
    // Authorization добавляет AuthInterceptor
    @GET("auth/check")
    suspend fun check(): CheckResponseDto
}
```

DTO (`@Serializable`, имена полей через `@SerialName`):

| DTO | Поля |
|---|---|
| `CredentialsDto` | `email: String`, `password: String` |
| `AuthResponseDto` | `access_token: String`, `refresh_token: String`, `user_id: Long` |
| `TokenPairDto` | `access_token: String`, `refresh_token: String` |
| `RefreshRequestDto` | `refresh_token: String` |
| `CheckResponseDto` | `is_valid: Boolean` |
| `ErrorDto` | `code: String`, `message: String` |

Ошибки HTTP приходят как `HttpException`; тело ошибки разбирается в `ErrorDto` в репозитории `:feature:auth`. `AuthManager` смотрит только на код ответа.

### Сессия (`:core:auth`)

```kotlin
interface AuthSessionInteractor {
    fun observeSession(): Flow<SessionState>
    suspend fun onLoginSuccess(tokens: AuthTokens, userId: Long)
    suspend fun onTokensRefreshed(tokens: AuthTokens)
    suspend fun logout()
    suspend fun onSessionExpired()
}

interface SessionChecker {
    // auth/check; при is_valid=false - refresh. Ошибки сети сессию не завершают.
    suspend fun checkSession()
}
```

`AuthManager` (класс `:core:auth`, не интерфейс фичам):

```kotlin
class AuthManager internal constructor(
    private val authApi: AuthApiService, // базовый клиент, без TokenAuthenticator
    private val stateHolder: AuthStateHolder,
    private val scope: CoroutineScope, // живёт столько же, сколько процесс
) {
    fun currentAccessToken(): String?
    // Single-flight: при параллельных вызовах выполняется один POST auth/refresh
    suspend fun refreshTokens(failedAccessToken: String?): RefreshResult
}

sealed interface RefreshResult {
    data class Success(val accessToken: String) : RefreshResult
    data object SessionExpired : RefreshResult // сессии нет: её завершил сервер или пользователь вышел
    data object NetworkError : RefreshResult
}
```

### Очистка данных (`:core:database`)

```kotlin
fun interface UserDataCleaner {
    // В одной транзакции: списки (товары - каскадом) и имена товаров. Настройки не трогает.
    suspend fun clearUserData()
}
```

Реализация `UserDataCleanerImpl(database: AppDatabase)` - `internal`, наружу `databaseModule` отдаёт только интерфейс. В тестах `:core:auth` вместо неё - фейк.

### Фича (`:feature:auth`)

```kotlin
interface AuthInteractor {
    suspend fun login(email: String, password: String): AuthResult
    suspend fun register(email: String, password: String): AuthResult
    suspend fun recoverPassword(email: String): AuthResult
}

sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val error: AuthError) : AuthResult
}
```

Маршруты и колбэки:

```kotlin
@Serializable data object AuthRoute
@Serializable data object RegistrationRoute
@Serializable data object RecoveryRoute

fun NavGraphBuilder.authScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    onRecoveryClick: () -> Unit,
)
fun NavGraphBuilder.registrationScreen(onRegisterSuccess: () -> Unit, onBack: () -> Unit)
fun NavGraphBuilder.recoveryScreen(onBack: () -> Unit)
```

## 6. Сетевые клиенты, refresh и `auth/check`

Два клиента в `:core:network`:

| Клиент | Квалификатор | Что подключено | Кто использует |
|---|---|---|---|
| базовый | `AuthQualifiers.baseRetrofit` | `Json`, таймауты, логирование, debug-TTL | `AuthApiService`: registration, login, refresh, recovery |
| авторизованный | `AuthQualifiers.authorizedRetrofit` | всё из базового + `AuthInterceptor` + `TokenAuthenticator` | `AuthCheckApiService` и будущие запросы с токеном |

- Ручки авторизации идут через базовый клиент: refresh не может запустить сам себя, DI-цикла нет.
- У клиентов должны быть **разные `Dispatcher`**: `baseClient.newBuilder()` без нового `Dispatcher` не подходит. `TokenAuthenticator` держит поток, пока идёт refresh, а на один хост `Dispatcher` пускает 5 запросов. При общем `Dispatcher` пять одновременных `401` займут все места, refresh не начнётся, и запросы зависнут.
- `Json { ignoreUnknownKeys = true }`.
- Таймауты: соединение 10 с, чтение и запись 15 с, весь запрос 30 с.
- `AuthInterceptor` берёт access-токен из `AuthManager` лениво (`lazy { get<AuthManager>() }`) и добавляет `Authorization: Bearer <token>`. Без сессии запрос уходит без заголовка.

### Refresh по 401 (`TokenAuthenticator`)

1. Авторизованный запрос получил `401`.
2. Если токен в запросе уже не совпадает с текущим, повторяем запрос с текущим: refresh сделал другой поток.
3. Иначе вызываем `AuthManager.refreshTokens(failedAccessToken)` через `runBlocking` - только на потоке OkHttp.
4. `Success` - повторяем запрос с новым токеном. `SessionExpired` или `NetworkError` - возвращаем `null`, запрос завершается с `401`.
5. Не больше 5 попыток на один запрос вместе с первой (по цепочке `priorResponse`).

`AuthManager.refreshTokens`:

- если текущий access уже не равен `failedAccessToken`, возвращает текущий без запроса;
- параллельные вызовы делят один запуск и получают его результат, в том числе ошибку;
- `200` с непустыми токенами → событие `TokensRefreshed`, `Success`;
- `401`/`403` или пустые токены в ответе → событие `SessionExpired`, результат `SessionExpired`;
- `IOException`, остальные коды и ответ, который не разбирается как JSON, → `NetworkError`, сессия и данные не меняются;
- запрос выполняется в `scope` процесса и доводится до конца, даже если вызвавшего отменили: иначе новый refresh-токен потеряется;
- событие несёт сессию, для которой обновлялись токены. `AuthStateHolder` сверяет её и применяет событие под одним `Mutex`: если пользователь вышел или вошёл заново, новая сессия и её данные не меняются;
- если очистка при истечении не удалась, исключение наружу не уходит, сессия остаётся, результат - `NetworkError`. Следующий refresh повторит попытку.

На стенде `auth/check` не отвечает `401`, поэтому на практике refresh запускает `SessionChecker`. `TokenAuthenticator` нужен для будущих запросов с токеном и проверяется тестами с MockWebServer.

### Фоновая проверка (`SessionChecker`)

- `:app` запускает её каждый раз, когда на экране появляются списки или товары: при старте приложения, после входа и при возврате из фона. Старт **не ждёт** ответа. Пока идёт одна проверка, вторая не начинается.
- Нет сессии - запрос не отправляется.
- `is_valid=true` - ничего не делаем.
- `is_valid=false` → `AuthManager.refreshTokens`; при `SessionExpired` сессия истекает (раздел 7).
- Сетевая ошибка, ошибка HTTP или непонятный ответ на `auth/check` сессию не завершают: офлайн пользователь продолжает работать со списками.

### Логирование и debug

- `HttpLoggingInterceptor` только в debug, уровень `HEADERS`, заголовки `Authorization` и `email` скрыты (`redactHeader`). Тела запросов и ответов (пароли, токены) не логируются. В release логирования нет.
- Debug-интерцептор добавляет `X-Debug-Access-Ttl` только к `auth/registration` и `auth/login`; значение 5-900 секунд задаёт константа `TTL_SECONDS` в `DebugAccessTtlInterceptor`, по умолчанию 900, как на стенде. Чтобы проверить refresh без ожидания, её уменьшают локально и входят заново.

## 7. Истечение сессии

Сессия истекает, когда refresh отвечает `401`/`403` (`INVALID_REFRESH_TOKEN`) или возвращает пустые токены.

1. `AuthManager` отправляет в `AuthStateHolder` событие `SessionExpired`.
2. Очищаются локальные данные (`UserDataCleaner`), токены (DataStore) и сессия в памяти. Тема и флаг онбординга остаются.
3. `observeSession()` эмитит `Unauthorized`.
4. `:app` переходит на `AuthRoute` с очисткой back stack и показывает «Сессия истекла, войдите снова».

Отличить истечение от выхода `:app` может сам: выход запускает он же. Переход `Authorized → Unauthorized`, который `:app` не инициировал, - истечение: `RootViewModel` отправляет `RootEvent.OpenAuth(isSessionExpired = true)`. При выходе в событии `false`, и сообщения нет. Повторное истечение во время фоновой проверки обрабатывается так же и не дублирует навигацию.

## 8. Выход и очистка данных

- Кнопка выхода (`ic_logout_24`) - в верхней панели или меню экрана списков, перед выходом `ConfirmDialog` «Выйти из аккаунта?».
- `:feature:lists` отдаёт только колбэк; `:app` вызывает `AuthSessionInteractor.logout()` и переходит на `AuthRoute` с очисткой back stack.
- `logout()` очищает локальные данные через `UserDataCleaner`, токены и сессию. Ручки выхода на сервере нет: токены на стенде остаются действительными до истечения срока.
- На `AuthRoute` ведёт сам конец сессии: `RootViewModel` видит переход `Authorized → Unauthorized` и отправляет `RootEvent.OpenAuth(isSessionExpired = false)`.
- Если очистить данные не удалось, сессия остаётся, на экране списков снэкбар «Не удалось выполнить действие», выход можно повторить.
- «Отмена» в диалоге ничего не меняет.

## 9. Старт и навигация

### Стартовый экран

`RootViewModel` ждёт флаг онбординга и восстановление сессии, затем один раз выбирает стартовый экран. Splash держится, пока состояние `Loading`.

| Онбординг показан | Сессия | Старт |
|---|---|---|
| нет | любая | `OnboardingRoute` |
| да | `Unauthorized` | `AuthRoute` |
| да | `Authorized` | `ListsRoute` |

Дальнейшие изменения сессии не пересоздают `NavHost`: на них реагирует навигация (разделы 7 и 8).

После process death back stack восстанавливается, только если его раздел (онбординг, авторизация, списки) совпадает со стартовым. Иначе, например когда вход завершился в фоне, а сохранён был экран входа, стек отбрасывается и открывается стартовый экран. Раздел хранится в `SavedStateHandle` у `RootViewModel`.

### Карта переходов

```text
OnboardingRoute ──> AuthRoute ──> ListsRoute ──> ProductsRoute(listId)
                     │   ^
                     │   └── back ── RegistrationRoute ── успех ──> ListsRoute
                     │   └── back ── RecoveryRoute
                     ├──> RegistrationRoute
                     └──> RecoveryRoute

ListsRoute ── выход / истечение сессии ──> AuthRoute (back stack очищен)
```

- Онбординг → `AuthRoute` с удалением онбординга из back stack.
- Успешный вход или регистрация → `ListsRoute` с удалением `AuthRoute`, `RegistrationRoute`, `RecoveryRoute` (`popUpTo<AuthRoute> { inclusive = true }`). Back со списков закрывает приложение.
- Back с `AuthRoute` закрывает приложение.
- Переходы выполняются только из состояния `RESUMED`, как в текущем `AppNavHost`.

### Обновление приложения

Пользователь, у которого уже есть локальные списки, после обновления попадает на авторизацию. Списки при этом не удаляются: очистка только при выходе и истечении сессии.

## 10. Экраны

Общее для трёх экранов:

- MVI по правилам [architecture.md](architecture.md): `UiState`, `Intent`, `Event` через `Channel`; ввод хранится в `SavedStateHandle`.
- Начальное состояние - пустая форма (поля пустые, ошибок нет, кнопка неактивна), без отдельного `Loading`.
- Ошибка поля появляется только после того, как пользователь начал вводить в это поле, и обновляется при каждом изменении.
- Кнопка неактивна, пока поля не прошли проверку, и во время запроса (защита от двойного тапа).
- Ввод сохраняется при повороте и после ошибки сервера.
- Контент прокручивается и учитывает клавиатуру (`verticalScroll` + `imePadding`): кнопка доступна с открытой клавиатурой в портретной и альбомной ориентации и на планшете.
- Поле email - клавиатура `Email`, поле пароля - `Password` с кнопкой «показать/скрыть».

### Правила валидации

Один валидатор в `:feature:auth` на три экрана, без Android-зависимостей, тексты ошибок в нём не хранятся.

| Поле | Правило | Ошибка |
|---|---|---|
| email | после `trim()` не пустой и соответствует `^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$` | `INVALID_EMAIL` |
| пароль | длина 7-128 символов, без `trim()` («длиннее 6 символов» по ТЗ) | `PASSWORD_TOO_SHORT`, `PASSWORD_TOO_LONG` |
| повтор пароля | совпадает с паролем; перепроверяется при изменении любого из двух полей | `PASSWORDS_MISMATCH` |

В API отправляется email после `trim()`. Повтор пароля в API не отправляется.

### Авторизация (`AuthRoute`)

- Поля: email, пароль. Кнопки: «Войти», «Зарегистрироваться», «Восстановить пароль».
- «Войти» → `AuthInteractor.login`; успех → `onLoginSuccess`.
- «Зарегистрироваться» → `RegistrationRoute`, «Восстановить пароль» → `RecoveryRoute`. Переходы доступны и во время ввода с ошибками.

### Регистрация (`RegistrationRoute`)

- Toolbar с «назад» на авторизацию. Поля: email, пароль, повтор пароля. Кнопка «Зарегистрироваться».
- «Зарегистрироваться» → `AuthInteractor.register`; `201` → `onRegisterSuccess`, сразу в списки без повторного входа.

### Восстановление пароля (`RecoveryRoute`)

- Toolbar с «назад» на авторизацию. Поле email. Кнопка «Отправить письмо для восстановления пароля».
- `200` → экран остаётся открытым и показывает нейтральный текст, который не раскрывает, есть ли аккаунт.

## 11. Ошибки

`AuthRepository` переводит ответ в `AuthError` (domain `:feature:auth`), ViewModel - в текст и место показа.

| Ответ | `AuthError` | Где показываем | Текст |
|---|---|---|---|
| `400 INVALID_EMAIL` | `INVALID_EMAIL` | под email | «Введите корректный email» |
| `400 PASSWORD_TOO_SHORT` | `PASSWORD_TOO_SHORT` | под паролем | «Пароль должен быть не короче 7 символов» |
| `400 PASSWORD_TOO_LONG` | `PASSWORD_TOO_LONG` | под паролем | «Пароль должен быть не длиннее 128 символов» |
| `400 INVALID_BODY` | `INVALID_BODY` | снэкбар | «Что-то пошло не так. Попробуйте ещё раз» |
| `401 INVALID_CREDENTIALS` (вход) | `INVALID_CREDENTIALS` | снэкбар, ввод сохраняется | «Неверный email или пароль» |
| `401 INVALID_REFRESH_TOKEN` | `INVALID_REFRESH_TOKEN` | - (только в `AuthManager`, ведёт к истечению сессии) | «Сессия истекла, войдите снова» |
| `409 USER_EXISTS` | `USER_EXISTS` | под email | «Пользователь с таким email уже существует» |
| `5xx` | `SERVER` | снэкбар | «Сервис временно недоступен. Попробуйте позже» |
| `IOException` | `NETWORK` | снэкбар | «Нет подключения к интернету» |
| другое, пустые токены, нет `user_id` | `UNKNOWN` | снэкбар | «Что-то пошло не так. Попробуйте ещё раз» |

Ошибки валидации на клиенте используют те же тексты, что и ответы `400`, плюс «Пароли не совпадают» для повтора пароля.

Если код ответа есть, а тело не разбирается в `ErrorDto`, ошибка определяется только по HTTP-коду: `400` на регистрации и входе - `INVALID_BODY`, `401` на входе - `INVALID_CREDENTIALS`, `409` - `USER_EXISTS`.

Нейтральный текст после восстановления: «Если аккаунт с таким email существует, мы отправили письмо для восстановления пароля».

## 12. Принятые решения и ограничения

| Решение | Почему |
|---|---|
| Свой стек на Retrofit + стенд, без Firebase | ТЗ разрешает моковое API; стенд повторяет контракт ТЗ и проверяет refresh |
| Два OkHttp-клиента | ручки авторизации не должны проходить через `TokenAuthenticator`, иначе refresh вызовет сам себя |
| Сессия и refresh в `:core:auth`, экраны в `:feature:auth` | сессия нужна `:app` и `:core:network`, экраны - только фиче |
| `UserDataCleaner` в `:core:database` | данные принадлежат базе, `:core:auth` только вызывает очистку |
| Выход и истечение сессии очищают списки | данные не привязаны к `user_id`: без очистки следующий пользователь увидит чужие списки |
| После обновления приложения списки не удаляются | очистка только по явному выходу или истечению сессии |
| Токены в Preferences DataStore без шифрования | учебный проект, refresh-токен живёт 30 дней на тестовом стенде; шифрование - отдельная задача при необходимости |
| Офлайн не разлогинивает | ошибки сети и `5xx` при check и refresh сессию не завершают |
| Регистрация сразу открывает списки | ответ `201` уже содержит токены |

Ограничения:

- ручки выхода нет: после выхода токены на сервере живут до истечения срока;
- смена аккаунта на одном устройстве начинается с пустых списков;
- письма восстановления не приходят;
- аккаунты на стенде не удаляются.

package ru.practicum.android.shoppinglist.core.auth.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.practicum.android.shoppinglist.core.auth.data.storage.AuthDataStore
import ru.practicum.android.shoppinglist.core.auth.data.storage.StoredSession
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import ru.practicum.android.shoppinglist.core.database.cleaner.UserDataCleaner
import java.io.IOException

/**
 * Единственный источник правды о сессии. Работает из памяти,
 * хранилище читается один раз - чтобы восстановить сессию после перезапуска.
 */
internal class AuthStateHolder(
    private val storage: AuthDataStore,
    private val userDataCleaner: UserDataCleaner,
    scope: CoroutineScope,
) {
    private val mutex = Mutex()

    /** null - сессия ещё не восстановлена. */
    private val session = MutableStateFlow<SessionState?>(null)

    init {
        scope.launch { mutex.withLock { restoreIfNeeded() } }
    }

    /** До окончания восстановления молчит, чтобы наружу не ушёл ложный Unauthorized. */
    fun observeSession(): Flow<SessionState> = session.filterNotNull()

    /** Для потоков OkHttp. До окончания восстановления токена ещё нет, поэтому Unauthorized. */
    fun currentSession(): SessionState = session.value ?: SessionState.Unauthorized

    /** События применяются по одному; начатое событие доводится до конца, даже если вызвавшего отменили. */
    suspend fun sendEvent(event: AuthEvent) {
        mutex.withLock {
            withContext(NonCancellable) {
                val current = restoreIfNeeded()
                when (event) {
                    is AuthEvent.LoginSuccess -> logIn(event)
                    is AuthEvent.TokensRefreshed -> if (current.matches(event.expected)) updateTokens(current, event)
                    is AuthEvent.SessionExpired -> if (current.matches(event.expected)) endSession(current)
                    AuthEvent.Logout -> endSession(current)
                }
            }
        }
    }

    private fun SessionState.matches(expected: SessionState.Authorized?) = expected == null || this == expected

    private suspend fun restoreIfNeeded(): SessionState =
        session.value ?: storage.observeSession().first().toSessionState().also { session.value = it }

    private suspend fun logIn(event: AuthEvent.LoginSuccess) {
        session.value = SessionState.Authorized(
            accessToken = event.tokens.accessToken,
            refreshToken = event.tokens.refreshToken,
            userId = event.userId,
        )
        saveQuietly { storage.saveSession(event.tokens, event.userId) }
    }

    private suspend fun updateTokens(current: SessionState, event: AuthEvent.TokensRefreshed) {
        // Ответ refresh мог прийти после выхода: он не должен вернуть сессию
        if (current !is SessionState.Authorized) return
        session.value = current.copy(
            accessToken = event.tokens.accessToken,
            refreshToken = event.tokens.refreshToken,
        )
        saveQuietly { storage.saveTokens(event.tokens) }
    }

    /**
     * Сначала данные, потом токены: если процесс прервётся посередине, сессия останется
     * и выход можно повторить. При обратном порядке списки достались бы следующему пользователю.
     */
    private suspend fun endSession(current: SessionState) {
        // Без сессии очищать нечего: списки, созданные до появления авторизации, остаются
        if (current !is SessionState.Authorized) return
        userDataCleaner.clearUserData()
        storage.clear()
        session.value = SessionState.Unauthorized
    }

    /** Сессия уже в памяти: если запись не удалась, пользователь работает дальше до перезапуска. */
    private suspend fun saveQuietly(save: suspend () -> Unit) {
        try {
            save()
        } catch (_: IOException) {
            // Восстановить сессию после перезапуска не получится, понадобится новый вход
        }
    }

    private fun StoredSession.toSessionState(): SessionState =
        if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank() || userId == null) {
            SessionState.Unauthorized
        } else {
            SessionState.Authorized(accessToken, refreshToken, userId)
        }
}

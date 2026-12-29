package ru.practicum.android.shoppinglist.core.auth.data.refresh

import android.database.SQLException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthApiService
import ru.practicum.android.shoppinglist.core.auth.data.dto.RefreshRequestDto
import ru.practicum.android.shoppinglist.core.auth.data.session.AuthEvent
import ru.practicum.android.shoppinglist.core.auth.data.session.AuthStateHolder
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED

/** Обновляет токены. [authApi] работает через базовый клиент, иначе refresh вызвал бы сам себя. */
class AuthManager internal constructor(
    private val authApi: AuthApiService,
    private val stateHolder: AuthStateHolder,
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private var running: RunningRefresh? = null

    fun currentAccessToken(): String? =
        (stateHolder.currentSession() as? SessionState.Authorized)?.accessToken

    /**
     * При параллельных вызовах запрос уходит один, его результат, в том числе ошибку, получают все.
     * [failedAccessToken] - токен, с которым запрос получил 401; null, если запрос ушёл без токена.
     */
    suspend fun refreshTokens(failedAccessToken: String?): RefreshResult {
        val session = stateHolder.observeSession().first()
        return if (session is SessionState.Authorized && session.accessToken == failedAccessToken) {
            joinOrStart(session).await()
        } else {
            session.toResult()
        }
    }

    /**
     * Запрос живёт в [scope], а не у вызвавшего: сервер уже мог заменить пару,
     * и если бросить ответ, новый refresh-токен потеряется.
     */
    private suspend fun joinOrStart(session: SessionState.Authorized): Deferred<RefreshResult> = mutex.withLock {
        running?.takeIf { it.session == session && it.result.isActive }?.result
            ?: scope.async { refresh(session) }.also { running = RunningRefresh(session, it) }
    }

    private suspend fun refresh(session: SessionState.Authorized): RefreshResult {
        // Пока ждали мьютекс, токены мог обновить предыдущий запуск
        val event = if (stateHolder.currentSession() == session) requestTokens(session) else null
        if (event != null) applyQuietly(event)
        val current = stateHolder.currentSession()
        return if (current == session) RefreshResult.NetworkError else current.toResult()
    }

    /** null - обновить не получилось, но сервер сессию не отклонил. */
    private suspend fun requestTokens(session: SessionState.Authorized): AuthEvent? =
        try {
            val response = authApi.refresh(RefreshRequestDto(session.refreshToken))
            if (response.accessToken.isBlank() || response.refreshToken.isBlank()) {
                AuthEvent.SessionExpired(expected = session)
            } else {
                AuthEvent.TokensRefreshed(
                    tokens = AuthTokens(response.accessToken, response.refreshToken),
                    expected = session,
                )
            }
        } catch (error: HttpException) {
            val isRejected = error.code() == HTTP_UNAUTHORIZED || error.code() == HTTP_FORBIDDEN
            if (isRejected) AuthEvent.SessionExpired(expected = session) else null
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            // Непонятный ответ - сбой сервера, а не отказ: данные из-за него не удаляем
            null
        }

    private suspend fun applyQuietly(event: AuthEvent) {
        try {
            stateHolder.sendEvent(event)
        } catch (_: IOException) {
            // Очистка не удалась: сессия осталась, следующий refresh повторит попытку
        } catch (_: SQLException) {
            // То же самое. Исключение на потоке OkHttp уронило бы приложение
        }
    }

    private fun SessionState.toResult(): RefreshResult = when (this) {
        is SessionState.Authorized -> RefreshResult.Success(accessToken)
        SessionState.Unauthorized -> RefreshResult.SessionExpired
    }

    private class RunningRefresh(val session: SessionState.Authorized, val result: Deferred<RefreshResult>)
}

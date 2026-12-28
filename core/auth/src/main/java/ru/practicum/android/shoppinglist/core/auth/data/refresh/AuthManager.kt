package ru.practicum.android.shoppinglist.core.auth.data.refresh

import android.database.SQLException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthApiService
import ru.practicum.android.shoppinglist.core.auth.data.dto.RefreshRequestDto
import ru.practicum.android.shoppinglist.core.auth.data.session.AuthStateHolder
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED

/** Обновляет токены. [authApi] работает через базовый клиент, иначе refresh вызвал бы сам себя. */
class AuthManager internal constructor(
    private val authApi: AuthApiService,
    private val stateHolder: AuthStateHolder,
    private val sessionInteractor: AuthSessionInteractor,
) {
    private val mutex = Mutex()

    fun currentAccessToken(): String? =
        (stateHolder.currentSession() as? SessionState.Authorized)?.accessToken

    /**
     * При параллельных вызовах запрос уходит один: остальные дождутся его и получат новый токен.
     * [failedAccessToken] - токен, с которым запрос получил 401; null, если запрос ушёл без токена.
     */
    suspend fun refreshTokens(failedAccessToken: String?): RefreshResult = mutex.withLock {
        val session = stateHolder.observeSession().first()
        if (session is SessionState.Authorized && session.accessToken == failedAccessToken) {
            // Сервер уже мог заменить пару: если бросить ответ, новый refresh-токен потеряется
            withContext(NonCancellable) { requestTokens(session) }
        } else {
            session.toResult()
        }
    }

    private suspend fun requestTokens(session: SessionState.Authorized): RefreshResult =
        try {
            val response = authApi.refresh(RefreshRequestDto(session.refreshToken))
            applyTokens(session, AuthTokens(response.accessToken, response.refreshToken))
        } catch (error: HttpException) {
            if (error.code() == HTTP_UNAUTHORIZED || error.code() == HTTP_FORBIDDEN) {
                expire(session)
            } else {
                RefreshResult.NetworkError
            }
        } catch (_: IOException) {
            RefreshResult.NetworkError
        } catch (_: SerializationException) {
            // Непонятный ответ - сбой сервера, а не отказ: данные из-за него не удаляем
            RefreshResult.NetworkError
        }

    private suspend fun applyTokens(session: SessionState.Authorized, tokens: AuthTokens): RefreshResult {
        if (tokens.accessToken.isBlank() || tokens.refreshToken.isBlank()) return expire(session)
        if (isCurrent(session)) sessionInteractor.onTokensRefreshed(tokens)
        return stateHolder.currentSession().toResult()
    }

    private suspend fun expire(session: SessionState.Authorized): RefreshResult {
        if (!isCurrent(session)) return stateHolder.currentSession().toResult()
        try {
            sessionInteractor.onSessionExpired()
        } catch (_: IOException) {
            // Очистка не удалась: сессия осталась, следующий refresh повторит попытку
        } catch (_: SQLException) {
            // То же самое. Исключение на потоке OkHttp уронило бы приложение
        }
        return RefreshResult.SessionExpired
    }

    /** Пока шёл запрос, пользователь мог выйти и войти снова: старый ответ новой сессии не касается. */
    private fun isCurrent(session: SessionState.Authorized) = stateHolder.currentSession() == session

    private fun SessionState.toResult(): RefreshResult = when (this) {
        is SessionState.Authorized -> RefreshResult.Success(accessToken)
        SessionState.Unauthorized -> RefreshResult.SessionExpired
    }
}

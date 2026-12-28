package ru.practicum.android.shoppinglist.core.auth.data.refresh

import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * По 401 обновляет токены и повторяет запрос. Подключается только к авторизованному клиенту.
 * Держит поток, пока идёт refresh, поэтому Dispatcher у него и у базового клиента должен быть разный.
 */
class TokenAuthenticator(private val authManager: AuthManager) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.attempts() >= MAX_ATTEMPTS) return null
        val failedToken = response.request.header(AUTHORIZATION)?.removePrefix(BEARER_PREFIX)
        // OkHttp вызывает authenticate на своём потоке и ждёт готовый запрос
        val result = runBlocking { authManager.refreshTokens(failedToken) }
        return (result as? RefreshResult.Success)?.let { success ->
            response.request.newBuilder()
                .header(AUTHORIZATION, BEARER_PREFIX + success.accessToken)
                .build()
        }
    }

    private fun Response.attempts(): Int = generateSequence(this) { it.priorResponse }.count()

    private companion object {
        const val AUTHORIZATION = "Authorization"
        const val BEARER_PREFIX = "Bearer "
        const val MAX_ATTEMPTS = 5
    }
}

package ru.practicum.android.shoppinglist.core.auth.data.refresh

import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import ru.practicum.android.shoppinglist.core.auth.data.api.AuthCheckApiService
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.core.auth.domain.SessionChecker
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import java.io.IOException

internal class SessionCheckerImpl(
    private val checkApi: AuthCheckApiService,
    private val authManager: AuthManager,
    private val sessionInteractor: AuthSessionInteractor,
) : SessionChecker {

    override suspend fun checkSession() {
        val session = sessionInteractor.observeSession().first() as? SessionState.Authorized ?: return
        if (isRejected()) authManager.refreshTokens(session.accessToken)
    }

    /** true, только если сервер прямо ответил, что токен недействителен. Любой сбой сессию не завершает. */
    private suspend fun isRejected(): Boolean =
        try {
            !checkApi.check().isValid
        } catch (_: IOException) {
            false
        } catch (_: HttpException) {
            false
        } catch (_: SerializationException) {
            false
        }
}

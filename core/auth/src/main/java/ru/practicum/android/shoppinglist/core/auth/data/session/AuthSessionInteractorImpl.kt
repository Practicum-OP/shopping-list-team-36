package ru.practicum.android.shoppinglist.core.auth.data.session

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState

internal class AuthSessionInteractorImpl(
    private val stateHolder: AuthStateHolder,
) : AuthSessionInteractor {

    override fun observeSession(): Flow<SessionState> = stateHolder.observeSession()

    override suspend fun onLoginSuccess(tokens: AuthTokens, userId: Long) =
        stateHolder.sendEvent(AuthEvent.LoginSuccess(tokens, userId))

    override suspend fun onTokensRefreshed(tokens: AuthTokens) =
        stateHolder.sendEvent(AuthEvent.TokensRefreshed(tokens))

    override suspend fun logout() = stateHolder.sendEvent(AuthEvent.Logout)

    override suspend fun onSessionExpired() = stateHolder.sendEvent(AuthEvent.SessionExpired())
}

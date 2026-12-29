package ru.practicum.android.shoppinglist.core.auth.data.session

import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState

/**
 * `expected` - сессия, к которой относится событие. Если к моменту применения она уже другая,
 * событие ничего не меняет. null - применить к любой текущей сессии.
 */
internal sealed interface AuthEvent {
    data class LoginSuccess(val tokens: AuthTokens, val userId: Long) : AuthEvent
    data class TokensRefreshed(
        val tokens: AuthTokens,
        val expected: SessionState.Authorized? = null,
    ) : AuthEvent
    data object Logout : AuthEvent
    data class SessionExpired(val expected: SessionState.Authorized? = null) : AuthEvent
}

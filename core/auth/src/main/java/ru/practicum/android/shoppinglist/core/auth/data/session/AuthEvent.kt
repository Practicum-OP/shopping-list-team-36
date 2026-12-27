package ru.practicum.android.shoppinglist.core.auth.data.session

import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens

internal sealed interface AuthEvent {
    data class LoginSuccess(val tokens: AuthTokens, val userId: Long) : AuthEvent
    data class TokensRefreshed(val tokens: AuthTokens) : AuthEvent
    data object Logout : AuthEvent
    data object SessionExpired : AuthEvent
}

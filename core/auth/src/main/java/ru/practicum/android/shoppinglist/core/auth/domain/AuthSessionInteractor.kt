package ru.practicum.android.shoppinglist.core.auth.domain

import kotlinx.coroutines.flow.Flow

interface AuthSessionInteractor {
    fun observeSession(): Flow<SessionState>
    suspend fun onLoginSuccess(tokens: AuthTokens, userId: Long)
    suspend fun onTokensRefreshed(tokens: AuthTokens)
    suspend fun logout()
    suspend fun onSessionExpired()
}

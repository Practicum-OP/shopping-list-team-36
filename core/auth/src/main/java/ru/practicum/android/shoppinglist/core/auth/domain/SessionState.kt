package ru.practicum.android.shoppinglist.core.auth.domain

sealed interface SessionState {
    data object Unauthorized : SessionState

    data class Authorized(
        val accessToken: String,
        val refreshToken: String,
        val userId: Long,
    ) : SessionState
}

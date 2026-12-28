package ru.practicum.android.shoppinglist.feature.auth.domain

import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens

sealed interface AuthRepositoryResult {
    data class Success(
        val tokens: AuthTokens,
        val userId: Long,
    ) : AuthRepositoryResult

    data class Failure(val error: AuthError) : AuthRepositoryResult
}

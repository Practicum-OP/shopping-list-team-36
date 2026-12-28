package ru.practicum.android.shoppinglist.feature.auth.domain

sealed interface AuthResult {
    data object Success : AuthResult

    data class Failure(val error: AuthError) : AuthResult
}

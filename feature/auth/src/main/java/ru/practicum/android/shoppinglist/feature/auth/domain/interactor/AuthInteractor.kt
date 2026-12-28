package ru.practicum.android.shoppinglist.feature.auth.domain.interactor

import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult

interface AuthInteractor {
    suspend fun login(email: String, password: String): AuthResult

    suspend fun register(email: String, password: String): AuthResult

    suspend fun recoverPassword(email: String): AuthResult
}

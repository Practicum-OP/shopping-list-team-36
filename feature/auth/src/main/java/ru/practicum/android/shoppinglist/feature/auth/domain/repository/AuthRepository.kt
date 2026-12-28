package ru.practicum.android.shoppinglist.feature.auth.domain.repository

import ru.practicum.android.shoppinglist.feature.auth.domain.AuthRepositoryResult
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult

interface AuthRepository {
    suspend fun register(email: String, password: String): AuthRepositoryResult

    suspend fun login(email: String, password: String): AuthRepositoryResult

    /** Возвращает [AuthResult.Success], если письмо для восстановления отправлено. */
    suspend fun recoverPassword(email: String): AuthResult
}

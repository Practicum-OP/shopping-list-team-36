package ru.practicum.android.shoppinglist.feature.auth.domain.repository

import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthRepositoryResult

interface AuthRepository {
    suspend fun register(email: String, password: String): AuthRepositoryResult

    suspend fun login(email: String, password: String): AuthRepositoryResult

    /** Возвращает ошибку или null, если письмо для восстановления отправлено. */
    suspend fun recoverPassword(email: String): AuthError?
}

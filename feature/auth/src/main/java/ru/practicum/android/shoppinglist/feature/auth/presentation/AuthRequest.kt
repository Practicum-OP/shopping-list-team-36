package ru.practicum.android.shoppinglist.feature.auth.presentation

import kotlinx.coroutines.CancellationException
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult

/**
 * Выполняет запрос через интерактор авторизации и приводит неожиданные исключения к [AuthError.UNKNOWN].
 *
 * Отмена корутины пробрасывается дальше, чтобы запрос корректно отменялся при уходе с экрана.
 */
@Suppress("TooGenericExceptionCaught")
internal suspend fun safeAuthRequest(request: suspend () -> AuthResult): AuthResult =
    try {
        request()
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        AuthResult.Failure(AuthError.UNKNOWN)
    }

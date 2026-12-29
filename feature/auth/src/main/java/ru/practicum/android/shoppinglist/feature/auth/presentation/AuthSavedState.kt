package ru.practicum.android.shoppinglist.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError

/**
 * Общие операции сохранения и восстановления ошибок auth-форм в [SavedStateHandle].
 *
 * Ошибки хранятся по имени enum, чтобы пережить пересоздание процесса.
 */

internal fun SavedStateHandle.restoreAuthFieldError(
    key: String,
    isTouched: Boolean,
    fallback: () -> AuthFieldError?,
): AuthFieldError? {
    if (!isTouched) return null

    val savedName = get<String>(key)
    return AuthFieldError.entries.firstOrNull { it.name == savedName } ?: fallback()
}

internal fun SavedStateHandle.saveAuthFieldError(key: String, error: AuthFieldError?) {
    this[key] = error?.name
}

internal fun SavedStateHandle.restoreAuthError(key: String): AuthError? {
    val savedName = get<String>(key) ?: return null
    return AuthError.entries.firstOrNull { it.name == savedName }
}

internal fun SavedStateHandle.saveAuthError(key: String, error: AuthError?) {
    this[key] = error?.name
}

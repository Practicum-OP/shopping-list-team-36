package ru.practicum.android.shoppinglist.feature.auth.domain.validation

/**
 * Ошибки валидации полей авторизации.
 *
 * Тексты для пользователя в enum не хранятся: их подставляет UI через строковые ресурсы.
 */
enum class AuthFieldError {
    INVALID_EMAIL,
    PASSWORD_TOO_SHORT,
    PASSWORD_TOO_LONG,
    PASSWORDS_MISMATCH,
}

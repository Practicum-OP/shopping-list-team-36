package ru.practicum.android.shoppinglist.feature.auth.domain

enum class AuthError {
    INVALID_EMAIL,
    PASSWORD_TOO_SHORT,
    PASSWORD_TOO_LONG,
    INVALID_BODY,
    INVALID_CREDENTIALS,
    INVALID_REFRESH_TOKEN,
    USER_EXISTS,
    SERVER,
    NETWORK,
    UNKNOWN,
}

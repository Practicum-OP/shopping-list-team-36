package ru.practicum.android.shoppinglist.core.auth.data.storage

/**
 * Содержимое хранилища как есть: любое поле может отсутствовать.
 * Можно ли по нему восстановить сессию, решает тот, кто читает.
 */
internal data class StoredSession(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val userId: Long? = null,
    val authStatus: String? = null,
)

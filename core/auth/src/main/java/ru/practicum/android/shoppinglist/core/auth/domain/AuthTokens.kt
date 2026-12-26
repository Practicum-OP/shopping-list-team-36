package ru.practicum.android.shoppinglist.core.auth.domain

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
)

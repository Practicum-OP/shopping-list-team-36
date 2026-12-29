package ru.practicum.android.shoppinglist.feature.auth.presentation

sealed interface AuthEvent {
    data object OpenMain : AuthEvent

    data object OpenRegistration : AuthEvent

    data object OpenRecovery : AuthEvent
}

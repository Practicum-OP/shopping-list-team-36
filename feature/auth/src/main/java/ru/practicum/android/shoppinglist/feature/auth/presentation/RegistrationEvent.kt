package ru.practicum.android.shoppinglist.feature.auth.presentation

sealed interface RegistrationEvent {
    data object OpenMain : RegistrationEvent

    data object OpenAuth : RegistrationEvent
}

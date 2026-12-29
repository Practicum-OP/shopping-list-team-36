package ru.practicum.android.shoppinglist.feature.auth.presentation

sealed interface RecoveryEvent {
    data object OpenAuth : RecoveryEvent
}

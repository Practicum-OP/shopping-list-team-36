package ru.practicum.android.shoppinglist.feature.auth.presentation

sealed interface AuthIntent {
    data class EmailChanged(val value: String) : AuthIntent

    data class PasswordChanged(val value: String) : AuthIntent

    data object TogglePasswordVisibility : AuthIntent

    data object LoginClicked : AuthIntent

    data object OpenRegistration : AuthIntent

    data object OpenRecovery : AuthIntent

    data object SnackbarShown : AuthIntent
}

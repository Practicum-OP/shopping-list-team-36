package ru.practicum.android.shoppinglist.feature.auth.presentation

sealed interface RegistrationIntent {
    data class EmailChanged(val value: String) : RegistrationIntent

    data class PasswordChanged(val value: String) : RegistrationIntent

    data class RepeatedPasswordChanged(val value: String) : RegistrationIntent

    data object TogglePasswordVisibility : RegistrationIntent

    data object ToggleRepeatedPasswordVisibility : RegistrationIntent

    data object RegisterClicked : RegistrationIntent

    data object BackClicked : RegistrationIntent

    data object SnackbarShown : RegistrationIntent
}

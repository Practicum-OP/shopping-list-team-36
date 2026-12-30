package ru.practicum.android.shoppinglist.feature.auth.presentation

sealed interface RecoveryIntent {
    data class EmailChanged(val value: String) : RecoveryIntent

    data object SendClicked : RecoveryIntent

    data object BackClicked : RecoveryIntent

    data object SnackbarShown : RecoveryIntent
}

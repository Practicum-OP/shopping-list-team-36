package ru.practicum.android.shoppinglist.feature.auth.presentation

import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthValidator

data class RecoveryUiState(
    val email: String = "",
    val emailError: AuthFieldError? = null,
    val isEmailTouched: Boolean = false,
    val isLoading: Boolean = false,
    val isEmailSent: Boolean = false,
    val snackbarError: AuthError? = null,
) {
    val isSendEnabled: Boolean
        get() = !isLoading &&
            !isEmailSent &&
            emailError == null &&
            AuthValidator.validateEmail(email) == null
}

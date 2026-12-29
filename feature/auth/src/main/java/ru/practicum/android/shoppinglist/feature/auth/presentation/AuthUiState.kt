package ru.practicum.android.shoppinglist.feature.auth.presentation

import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthValidator

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val emailError: AuthFieldError? = null,
    val passwordError: AuthFieldError? = null,
    val isEmailTouched: Boolean = false,
    val isPasswordTouched: Boolean = false,
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val snackbarError: AuthError? = null,
) {
    val isLoginEnabled: Boolean
        get() = !isLoading &&
            emailError == null &&
            passwordError == null &&
            AuthValidator.validateEmail(email) == null &&
            AuthValidator.validatePassword(password) == null
}

package ru.practicum.android.shoppinglist.feature.auth.presentation

import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthValidator

data class RegistrationUiState(
    val email: String = "",
    val password: String = "",
    val repeatedPassword: String = "",
    val emailError: AuthFieldError? = null,
    val passwordError: AuthFieldError? = null,
    val repeatedPasswordError: AuthFieldError? = null,
    val emailServerError: AuthError? = null,
    val isEmailTouched: Boolean = false,
    val isPasswordTouched: Boolean = false,
    val isRepeatedPasswordTouched: Boolean = false,
    val isPasswordVisible: Boolean = false,
    val isRepeatedPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val snackbarError: AuthError? = null,
) {
    val isRegisterEnabled: Boolean
        get() = !isLoading &&
            emailError == null &&
            passwordError == null &&
            repeatedPasswordError == null &&
            emailServerError == null &&
            AuthValidator.validateEmail(email) == null &&
            AuthValidator.validatePassword(password) == null &&
            AuthValidator.validatePasswordsMatch(password, repeatedPassword) == null
}

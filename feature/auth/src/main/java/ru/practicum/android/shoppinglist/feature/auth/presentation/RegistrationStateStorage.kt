package ru.practicum.android.shoppinglist.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthValidator

/**
 * Сохраняет и восстанавливает состояние формы регистрации в [SavedStateHandle].
 */
internal class RegistrationStateStorage(
    private val savedStateHandle: SavedStateHandle,
) {

    fun restore(): RegistrationUiState {
        val email = savedStateHandle.get<String>(KEY_EMAIL).orEmpty()
        val password = savedStateHandle.get<String>(KEY_PASSWORD).orEmpty()
        val repeatedPassword = savedStateHandle.get<String>(KEY_REPEATED_PASSWORD).orEmpty()
        val isEmailTouched = savedStateHandle.get<Boolean>(KEY_EMAIL_TOUCHED) ?: false
        val isPasswordTouched = savedStateHandle.get<Boolean>(KEY_PASSWORD_TOUCHED) ?: false
        val isRepeatedPasswordTouched = savedStateHandle.get<Boolean>(KEY_REPEATED_PASSWORD_TOUCHED) ?: false

        return RegistrationUiState(
            email = email,
            password = password,
            repeatedPassword = repeatedPassword,
            emailError = savedStateHandle.restoreAuthFieldError(
                key = KEY_EMAIL_ERROR,
                isTouched = isEmailTouched,
                fallback = { AuthValidator.validateEmail(email) },
            ),
            passwordError = savedStateHandle.restoreAuthFieldError(
                key = KEY_PASSWORD_ERROR,
                isTouched = isPasswordTouched,
                fallback = { AuthValidator.validatePassword(password) },
            ),
            repeatedPasswordError = savedStateHandle.restoreAuthFieldError(
                key = KEY_REPEATED_PASSWORD_ERROR,
                isTouched = isRepeatedPasswordTouched,
                fallback = { AuthValidator.validatePasswordsMatch(password, repeatedPassword) },
            ),
            emailServerError = savedStateHandle.restoreAuthError(KEY_EMAIL_SERVER_ERROR),
            isEmailTouched = isEmailTouched,
            isPasswordTouched = isPasswordTouched,
            isRepeatedPasswordTouched = isRepeatedPasswordTouched,
            isPasswordVisible = savedStateHandle.get<Boolean>(KEY_PASSWORD_VISIBLE) ?: false,
            isRepeatedPasswordVisible = savedStateHandle.get<Boolean>(KEY_REPEATED_PASSWORD_VISIBLE) ?: false,
        )
    }

    fun persist(state: RegistrationUiState) {
        savedStateHandle[KEY_EMAIL] = state.email
        savedStateHandle[KEY_PASSWORD] = state.password
        savedStateHandle[KEY_REPEATED_PASSWORD] = state.repeatedPassword
        savedStateHandle[KEY_EMAIL_TOUCHED] = state.isEmailTouched
        savedStateHandle[KEY_PASSWORD_TOUCHED] = state.isPasswordTouched
        savedStateHandle[KEY_REPEATED_PASSWORD_TOUCHED] = state.isRepeatedPasswordTouched
        savedStateHandle.saveAuthFieldError(KEY_EMAIL_ERROR, state.emailError)
        savedStateHandle.saveAuthFieldError(KEY_PASSWORD_ERROR, state.passwordError)
        savedStateHandle.saveAuthFieldError(KEY_REPEATED_PASSWORD_ERROR, state.repeatedPasswordError)
        savedStateHandle.saveAuthError(KEY_EMAIL_SERVER_ERROR, state.emailServerError)
        savedStateHandle[KEY_PASSWORD_VISIBLE] = state.isPasswordVisible
        savedStateHandle[KEY_REPEATED_PASSWORD_VISIBLE] = state.isRepeatedPasswordVisible
    }

    private companion object {
        const val KEY_EMAIL = "registration_email"
        const val KEY_PASSWORD = "registration_password"
        const val KEY_REPEATED_PASSWORD = "registration_repeated_password"
        const val KEY_EMAIL_TOUCHED = "registration_email_touched"
        const val KEY_PASSWORD_TOUCHED = "registration_password_touched"
        const val KEY_REPEATED_PASSWORD_TOUCHED = "registration_repeated_password_touched"
        const val KEY_EMAIL_ERROR = "registration_email_error"
        const val KEY_PASSWORD_ERROR = "registration_password_error"
        const val KEY_REPEATED_PASSWORD_ERROR = "registration_repeated_password_error"
        const val KEY_EMAIL_SERVER_ERROR = "registration_email_server_error"
        const val KEY_PASSWORD_VISIBLE = "registration_password_visible"
        const val KEY_REPEATED_PASSWORD_VISIBLE = "registration_repeated_password_visible"
    }
}

package ru.practicum.android.shoppinglist.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthValidator

/**
 * Сохраняет и восстанавливает состояние формы восстановления пароля в [SavedStateHandle].
 */
internal class RecoveryStateStorage(
    private val savedStateHandle: SavedStateHandle,
) {

    fun restore(): RecoveryUiState {
        val email = savedStateHandle.get<String>(KEY_EMAIL).orEmpty()
        val isEmailTouched = savedStateHandle.get<Boolean>(KEY_EMAIL_TOUCHED) ?: false

        return RecoveryUiState(
            email = email,
            emailError = savedStateHandle.restoreAuthFieldError(
                key = KEY_EMAIL_ERROR,
                isTouched = isEmailTouched,
                fallback = { AuthValidator.validateEmail(email) },
            ),
            isEmailTouched = isEmailTouched,
            isEmailSent = savedStateHandle.get<Boolean>(KEY_EMAIL_SENT) ?: false,
        )
    }

    fun persist(state: RecoveryUiState) {
        savedStateHandle[KEY_EMAIL] = state.email
        savedStateHandle[KEY_EMAIL_TOUCHED] = state.isEmailTouched
        savedStateHandle[KEY_EMAIL_SENT] = state.isEmailSent
        savedStateHandle.saveAuthFieldError(KEY_EMAIL_ERROR, state.emailError)
    }

    private companion object {
        const val KEY_EMAIL = "recovery_email"
        const val KEY_EMAIL_TOUCHED = "recovery_email_touched"
        const val KEY_EMAIL_ERROR = "recovery_email_error"
        const val KEY_EMAIL_SENT = "recovery_email_sent"
    }
}

package ru.practicum.android.shoppinglist.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult
import ru.practicum.android.shoppinglist.feature.auth.domain.interactor.AuthInteractor
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthValidator

class AuthViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val authInteractor: AuthInteractor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(restoreState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events: Flow<AuthEvent> = _events.receiveAsFlow()

    fun onIntent(intent: AuthIntent) {
        when (intent) {
            is AuthIntent.EmailChanged -> changeEmail(intent.value)
            is AuthIntent.PasswordChanged -> changePassword(intent.value)
            AuthIntent.TogglePasswordVisibility -> if (!_uiState.value.isLoading) {
                setState { it.copy(isPasswordVisible = !it.isPasswordVisible) }
            }
            AuthIntent.LoginClicked -> submitLogin()
            AuthIntent.OpenRegistration -> navigate(AuthEvent.OpenRegistration)
            AuthIntent.OpenRecovery -> navigate(AuthEvent.OpenRecovery)
            AuthIntent.SnackbarShown -> if (_uiState.value.snackbarError != null) {
                setState { it.copy(snackbarError = null) }
            }
        }
    }

    private fun changeEmail(value: String) {
        if (_uiState.value.isLoading) return

        setState {
            it.copy(
                email = value,
                isEmailTouched = true,
                emailError = AuthValidator.validateEmail(value),
                snackbarError = null,
            )
        }
    }

    private fun changePassword(value: String) {
        if (_uiState.value.isLoading) return

        setState {
            it.copy(
                password = value,
                isPasswordTouched = true,
                passwordError = AuthValidator.validatePassword(value),
                snackbarError = null,
            )
        }
    }

    private fun navigate(event: AuthEvent) {
        if (_uiState.value.isLoading) return

        // Снекбар - разовое сообщение экрана, при уходе он не должен всплыть при возврате.
        if (_uiState.value.snackbarError != null) {
            setState { it.copy(snackbarError = null) }
        }
        _events.trySend(event)
    }

    @Suppress("TooGenericExceptionCaught")
    private fun submitLogin() {
        val currentState = _uiState.value
        if (!currentState.isLoginEnabled) return

        setState { it.copy(isLoading = true, snackbarError = null) }

        viewModelScope.launch {
            val result = try {
                authInteractor.login(currentState.email, currentState.password)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                AuthResult.Failure(AuthError.UNKNOWN)
            }

            when (result) {
                AuthResult.Success -> {
                    setState { it.copy(isLoading = false) }
                    _events.send(AuthEvent.OpenMain)
                }

                is AuthResult.Failure -> handleError(result.error)
            }
        }
    }

    private fun handleError(error: AuthError) {
        when (error) {
            AuthError.INVALID_EMAIL -> setState {
                it.copy(
                    isLoading = false,
                    emailError = AuthFieldError.INVALID_EMAIL,
                    isEmailTouched = true,
                    snackbarError = null,
                )
            }

            AuthError.PASSWORD_TOO_SHORT -> setState {
                it.copy(
                    isLoading = false,
                    passwordError = AuthFieldError.PASSWORD_TOO_SHORT,
                    isPasswordTouched = true,
                    snackbarError = null,
                )
            }

            AuthError.PASSWORD_TOO_LONG -> setState {
                it.copy(
                    isLoading = false,
                    passwordError = AuthFieldError.PASSWORD_TOO_LONG,
                    isPasswordTouched = true,
                    snackbarError = null,
                )
            }

            else -> setState { it.copy(isLoading = false, snackbarError = error) }
        }
    }

    private fun setState(transform: (AuthUiState) -> AuthUiState) {
        val updatedState = transform(_uiState.value)
        _uiState.value = updatedState
        persistState(updatedState)
    }

    private fun restoreState(): AuthUiState {
        val email = savedStateHandle.get<String>(KEY_EMAIL).orEmpty()
        val password = savedStateHandle.get<String>(KEY_PASSWORD).orEmpty()
        val isEmailTouched = savedStateHandle.get<Boolean>(KEY_EMAIL_TOUCHED) ?: false
        val isPasswordTouched = savedStateHandle.get<Boolean>(KEY_PASSWORD_TOUCHED) ?: false

        return AuthUiState(
            email = email,
            password = password,
            emailError = restoreError(
                key = KEY_EMAIL_ERROR,
                isTouched = isEmailTouched,
                fallback = { AuthValidator.validateEmail(email) },
            ),
            passwordError = restoreError(
                key = KEY_PASSWORD_ERROR,
                isTouched = isPasswordTouched,
                fallback = { AuthValidator.validatePassword(password) },
            ),
            isEmailTouched = isEmailTouched,
            isPasswordTouched = isPasswordTouched,
            isPasswordVisible = savedStateHandle.get<Boolean>(KEY_PASSWORD_VISIBLE) ?: false,
        )
    }

    private fun restoreError(
        key: String,
        isTouched: Boolean,
        fallback: () -> AuthFieldError?,
    ): AuthFieldError? {
        if (!isTouched) return null

        val savedName = savedStateHandle.get<String>(key)
        return AuthFieldError.entries.firstOrNull { it.name == savedName } ?: fallback()
    }

    private fun persistState(state: AuthUiState) {
        savedStateHandle[KEY_EMAIL] = state.email
        savedStateHandle[KEY_PASSWORD] = state.password
        savedStateHandle[KEY_EMAIL_TOUCHED] = state.isEmailTouched
        savedStateHandle[KEY_PASSWORD_TOUCHED] = state.isPasswordTouched
        savedStateHandle[KEY_EMAIL_ERROR] = state.emailError?.name
        savedStateHandle[KEY_PASSWORD_ERROR] = state.passwordError?.name
        savedStateHandle[KEY_PASSWORD_VISIBLE] = state.isPasswordVisible
    }

    private companion object {
        const val KEY_EMAIL = "auth_email"
        const val KEY_PASSWORD = "auth_password"
        const val KEY_EMAIL_TOUCHED = "auth_email_touched"
        const val KEY_PASSWORD_TOUCHED = "auth_password_touched"
        const val KEY_EMAIL_ERROR = "auth_email_error"
        const val KEY_PASSWORD_ERROR = "auth_password_error"
        const val KEY_PASSWORD_VISIBLE = "auth_password_visible"
    }
}

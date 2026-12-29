package ru.practicum.android.shoppinglist.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

class RegistrationViewModel(
    savedStateHandle: SavedStateHandle,
    private val authInteractor: AuthInteractor,
) : ViewModel() {

    private val stateStorage = RegistrationStateStorage(savedStateHandle)

    private val _uiState = MutableStateFlow(stateStorage.restore())
    val uiState: StateFlow<RegistrationUiState> = _uiState.asStateFlow()

    private val _events = Channel<RegistrationEvent>(Channel.BUFFERED)
    val events: Flow<RegistrationEvent> = _events.receiveAsFlow()

    fun onIntent(intent: RegistrationIntent) {
        when (intent) {
            is RegistrationIntent.EmailChanged -> changeEmail(intent.value)
            is RegistrationIntent.PasswordChanged -> changePassword(intent.value)
            is RegistrationIntent.RepeatedPasswordChanged -> changeRepeatedPassword(intent.value)
            RegistrationIntent.TogglePasswordVisibility -> togglePasswordVisibility()
            RegistrationIntent.ToggleRepeatedPasswordVisibility -> toggleRepeatedPasswordVisibility()
            RegistrationIntent.RegisterClicked -> submitRegistration()
            RegistrationIntent.BackClicked -> navigate(RegistrationEvent.OpenAuth)
            RegistrationIntent.SnackbarShown -> if (_uiState.value.snackbarError != null) {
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
                emailServerError = null,
                snackbarError = null,
            )
        }
    }

    private fun changePassword(value: String) {
        val currentState = _uiState.value
        if (currentState.isLoading) return

        setState { state ->
            state.copy(
                password = value,
                isPasswordTouched = true,
                passwordError = AuthValidator.validatePassword(value),
                repeatedPasswordError = if (state.isRepeatedPasswordTouched) {
                    AuthValidator.validatePasswordsMatch(value, state.repeatedPassword)
                } else {
                    null
                },
                snackbarError = null,
            )
        }
    }

    private fun changeRepeatedPassword(value: String) {
        if (_uiState.value.isLoading) return

        setState { state ->
            state.copy(
                repeatedPassword = value,
                isRepeatedPasswordTouched = true,
                repeatedPasswordError = AuthValidator.validatePasswordsMatch(state.password, value),
                snackbarError = null,
            )
        }
    }

    private fun togglePasswordVisibility() {
        if (_uiState.value.isLoading) return

        setState { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    private fun toggleRepeatedPasswordVisibility() {
        if (_uiState.value.isLoading) return

        setState { it.copy(isRepeatedPasswordVisible = !it.isRepeatedPasswordVisible) }
    }

    private fun navigate(event: RegistrationEvent) {
        // Снекбар - разовое сообщение экрана, при уходе он не должен всплыть при возврате.
        if (_uiState.value.snackbarError != null) {
            setState { it.copy(snackbarError = null) }
        }
        _events.trySend(event)
    }

    private fun submitRegistration() {
        val currentState = _uiState.value
        if (!currentState.isRegisterEnabled) return

        setState { it.copy(isLoading = true, snackbarError = null) }

        viewModelScope.launch {
            val result = safeAuthRequest {
                authInteractor.register(currentState.email, currentState.password)
            }

            when (result) {
                AuthResult.Success -> {
                    setState { it.copy(isLoading = false) }
                    _events.send(RegistrationEvent.OpenMain)
                }

                is AuthResult.Failure -> handleError(result.error)
            }
        }
    }

    private fun handleError(error: AuthError) {
        when (error) {
            AuthError.USER_EXISTS -> setState {
                it.copy(
                    isLoading = false,
                    emailServerError = error,
                    isEmailTouched = true,
                    snackbarError = null,
                )
            }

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

    private fun setState(transform: (RegistrationUiState) -> RegistrationUiState) {
        val updatedState = transform(_uiState.value)
        _uiState.value = updatedState
        stateStorage.persist(updatedState)
    }
}

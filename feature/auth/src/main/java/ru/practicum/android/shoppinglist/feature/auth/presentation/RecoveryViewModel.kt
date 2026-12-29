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

class RecoveryViewModel(
    savedStateHandle: SavedStateHandle,
    private val authInteractor: AuthInteractor,
) : ViewModel() {

    private val stateStorage = RecoveryStateStorage(savedStateHandle)

    private val _uiState = MutableStateFlow(stateStorage.restore())
    val uiState: StateFlow<RecoveryUiState> = _uiState.asStateFlow()

    private val _events = Channel<RecoveryEvent>(Channel.BUFFERED)
    val events: Flow<RecoveryEvent> = _events.receiveAsFlow()

    fun onIntent(intent: RecoveryIntent) {
        when (intent) {
            is RecoveryIntent.EmailChanged -> changeEmail(intent.value)
            RecoveryIntent.SendClicked -> submitRecovery()
            RecoveryIntent.BackClicked -> navigate(RecoveryEvent.OpenAuth)
            RecoveryIntent.SnackbarShown -> if (_uiState.value.snackbarError != null) {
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
                isEmailSent = false,
                snackbarError = null,
            )
        }
    }

    private fun navigate(event: RecoveryEvent) {
        // Снекбар - разовое сообщение экрана, при уходе он не должен всплыть при возврате.
        if (_uiState.value.snackbarError != null) {
            setState { it.copy(snackbarError = null) }
        }
        _events.trySend(event)
    }

    private fun submitRecovery() {
        val currentState = _uiState.value
        if (!currentState.isSendEnabled) return

        setState { it.copy(isLoading = true, snackbarError = null) }

        viewModelScope.launch {
            val result = safeAuthRequest {
                authInteractor.recoverPassword(currentState.email)
            }

            when (result) {
                AuthResult.Success -> setState {
                    it.copy(
                        isLoading = false,
                        isEmailSent = true,
                    )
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

            else -> setState { it.copy(isLoading = false, snackbarError = error) }
        }
    }

    private fun setState(transform: (RecoveryUiState) -> RecoveryUiState) {
        val updatedState = transform(_uiState.value)
        _uiState.value = updatedState
        stateStorage.persist(updatedState)
    }
}

package ru.practicum.android.shoppinglist.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthValidator

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val interactor = FakeAuthInteractor()
    private val savedStateHandle = SavedStateHandle()
    private val viewModel by lazy { RegistrationViewModel(savedStateHandle, interactor) }

    @Test
    fun initialStateIsEmptyFormWithDisabledRegister() {
        val state = viewModel.uiState.value

        assertEquals("", state.email)
        assertEquals("", state.password)
        assertEquals("", state.repeatedPassword)
        assertNull(state.emailError)
        assertNull(state.passwordError)
        assertNull(state.repeatedPasswordError)
        assertNull(state.emailServerError)
        assertFalse(state.isEmailTouched)
        assertFalse(state.isPasswordTouched)
        assertFalse(state.isRepeatedPasswordTouched)
        assertFalse(state.isLoading)
        assertNull(state.snackbarError)
        assertFalse(state.isRegisterEnabled)
    }

    @Test
    fun fieldErrorsAppearAfterInputAndDisappearWhenValueBecomesValid() = runTest {
        viewModel.onIntent(RegistrationIntent.EmailChanged("user@"))
        assertEquals(AuthFieldError.INVALID_EMAIL, viewModel.uiState.value.emailError)
        assertFalse(viewModel.uiState.value.isRegisterEnabled)

        viewModel.onIntent(RegistrationIntent.EmailChanged(EMAIL))
        assertNull(viewModel.uiState.value.emailError)

        viewModel.onIntent(RegistrationIntent.PasswordChanged("123456"))
        assertEquals(AuthFieldError.PASSWORD_TOO_SHORT, viewModel.uiState.value.passwordError)
        assertNull(viewModel.uiState.value.repeatedPasswordError)
        assertFalse(viewModel.uiState.value.isRegisterEnabled)

        viewModel.onIntent(RegistrationIntent.PasswordChanged(PASSWORD))
        assertNull(viewModel.uiState.value.passwordError)

        viewModel.onIntent(RegistrationIntent.RepeatedPasswordChanged("123456"))
        assertTrue(viewModel.uiState.value.isRepeatedPasswordTouched)
        assertEquals(AuthFieldError.PASSWORDS_MISMATCH, viewModel.uiState.value.repeatedPasswordError)
        assertFalse(viewModel.uiState.value.isRegisterEnabled)

        viewModel.onIntent(RegistrationIntent.RepeatedPasswordChanged(PASSWORD))
        assertNull(viewModel.uiState.value.repeatedPasswordError)
        assertTrue(viewModel.uiState.value.isRegisterEnabled)
    }

    @Test
    fun changingPasswordUpdatesRepeatedPasswordMismatch() = runTest {
        viewModel.fillValidForm()
        assertTrue(viewModel.uiState.value.isRegisterEnabled)

        viewModel.onIntent(RegistrationIntent.PasswordChanged("another1"))
        assertEquals(AuthFieldError.PASSWORDS_MISMATCH, viewModel.uiState.value.repeatedPasswordError)
        assertFalse(viewModel.uiState.value.isRegisterEnabled)

        viewModel.onIntent(RegistrationIntent.PasswordChanged(PASSWORD))
        assertNull(viewModel.uiState.value.repeatedPasswordError)
        assertTrue(viewModel.uiState.value.isRegisterEnabled)
    }

    @Test
    fun changingPasswordBeforeRepeatedPasswordIsTouchedDoesNotShowMismatch() = runTest {
        viewModel.onIntent(RegistrationIntent.PasswordChanged(PASSWORD))

        assertNull(viewModel.uiState.value.repeatedPasswordError)
        assertFalse(viewModel.uiState.value.isRepeatedPasswordTouched)
        assertFalse(viewModel.uiState.value.isRegisterEnabled)
    }

    @Test
    fun tooLongPasswordDisablesRegister() = runTest {
        viewModel.onIntent(RegistrationIntent.EmailChanged(EMAIL))
        viewModel.onIntent(RegistrationIntent.PasswordChanged("a".repeat(AuthValidator.MAX_PASSWORD_LENGTH + 1)))
        viewModel.onIntent(
            RegistrationIntent.RepeatedPasswordChanged("a".repeat(AuthValidator.MAX_PASSWORD_LENGTH + 1)),
        )

        val state = viewModel.uiState.value
        assertEquals(AuthFieldError.PASSWORD_TOO_LONG, state.passwordError)
        assertFalse(state.isRegisterEnabled)
    }

    @Test
    fun emailWithSurroundingSpacesIsValid() = runTest {
        viewModel.onIntent(RegistrationIntent.EmailChanged("  $EMAIL  "))
        viewModel.onIntent(RegistrationIntent.PasswordChanged(PASSWORD))
        viewModel.onIntent(RegistrationIntent.RepeatedPasswordChanged(PASSWORD))

        assertNull(viewModel.uiState.value.emailError)
        assertTrue(viewModel.uiState.value.isRegisterEnabled)
    }

    @Test
    fun registerSuccessEmitsOpenMainAndSendsNoRepeatedPassword() = runTest {
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)

            assertEquals(RegistrationEvent.OpenMain, awaitItem())
            assertFalse(viewModel.uiState.value.isLoading)
        }
        assertEquals(listOf(EMAIL to PASSWORD), interactor.registerRequests)
    }

    @Test
    fun repeatedRegisterDuringRequestIsIgnored() = runTest {
        val registerGate = CompletableDeferred<AuthResult>()
        interactor.registerGate = registerGate
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)

            assertTrue(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.isRegisterEnabled)

            viewModel.onIntent(RegistrationIntent.RegisterClicked)
            viewModel.onIntent(RegistrationIntent.EmailChanged("other@mail.ru"))
            assertEquals(1, interactor.registerCalls)
            assertEquals(EMAIL, viewModel.uiState.value.email)
            expectNoEvents()

            registerGate.complete(AuthResult.Success)

            assertEquals(RegistrationEvent.OpenMain, awaitItem())
            assertFalse(viewModel.uiState.value.isLoading)
        }
    }

    @Test
    fun backIntentDuringRequestEmitsOpenAuth() = runTest {
        val registerGate = CompletableDeferred<AuthResult>()
        interactor.registerGate = registerGate
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)
            assertTrue(viewModel.uiState.value.isLoading)

            viewModel.onIntent(RegistrationIntent.BackClicked)

            assertEquals(RegistrationEvent.OpenAuth, awaitItem())
        }

        registerGate.complete(AuthResult.Success)
    }

    @Test
    fun userExistsIsShownUnderEmailAndPreservesInput() = runTest {
        interactor.registerResult = AuthResult.Failure(AuthError.USER_EXISTS)
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)
            expectNoEvents()
        }

        val state = viewModel.uiState.value
        assertEquals(AuthError.USER_EXISTS, state.emailServerError)
        assertNull(state.emailError)
        assertNull(state.snackbarError)
        assertEquals(EMAIL, state.email)
        assertEquals(PASSWORD, state.password)
        assertEquals(PASSWORD, state.repeatedPassword)
        assertFalse(state.isLoading)
        assertFalse(state.isRegisterEnabled)

        viewModel.onIntent(RegistrationIntent.EmailChanged("new@mail.ru"))
        assertNull(viewModel.uiState.value.emailServerError)
        assertTrue(viewModel.uiState.value.isRegisterEnabled)
    }

    @Test
    fun networkAndServerErrorsShowSnackbarAndKeepInput() = runTest {
        listOf(AuthError.NETWORK, AuthError.SERVER, AuthError.UNKNOWN).forEach { error ->
            interactor.registerResult = AuthResult.Failure(error)
            viewModel.fillValidForm()

            viewModel.events.test {
                viewModel.onIntent(RegistrationIntent.RegisterClicked)
                expectNoEvents()
            }

            val state = viewModel.uiState.value
            assertEquals(error, state.snackbarError)
            assertEquals(EMAIL, state.email)
            assertEquals(PASSWORD, state.password)
            assertEquals(PASSWORD, state.repeatedPassword)
            assertFalse(state.isLoading)
        }
    }

    @Test
    fun badRequestErrorsAreShownUnderFields() = runTest {
        val cases = listOf(
            AuthError.INVALID_EMAIL to AuthFieldError.INVALID_EMAIL,
            AuthError.PASSWORD_TOO_SHORT to AuthFieldError.PASSWORD_TOO_SHORT,
            AuthError.PASSWORD_TOO_LONG to AuthFieldError.PASSWORD_TOO_LONG,
        )

        cases.forEach { (authError, fieldError) ->
            interactor.registerResult = AuthResult.Failure(authError)
            viewModel.fillValidForm()

            viewModel.events.test {
                viewModel.onIntent(RegistrationIntent.RegisterClicked)
                expectNoEvents()
            }

            val state = viewModel.uiState.value
            when (fieldError) {
                AuthFieldError.INVALID_EMAIL -> assertEquals(fieldError, state.emailError)
                AuthFieldError.PASSWORD_TOO_SHORT,
                AuthFieldError.PASSWORD_TOO_LONG -> assertEquals(fieldError, state.passwordError)

                AuthFieldError.PASSWORDS_MISMATCH -> error("Unexpected field error")
            }
            assertNull(state.snackbarError)
            assertFalse(state.isLoading)
            assertFalse(state.isRegisterEnabled)
        }
    }

    @Test
    fun editingFieldClearsSnackbarError() = runTest {
        interactor.registerResult = AuthResult.Failure(AuthError.NETWORK)
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)
            expectNoEvents()
            assertEquals(AuthError.NETWORK, viewModel.uiState.value.snackbarError)

            viewModel.onIntent(RegistrationIntent.EmailChanged(EMAIL))
            assertNull(viewModel.uiState.value.snackbarError)
        }
    }

    @Test
    fun snackbarShownClearsSnackbarError() = runTest {
        interactor.registerResult = AuthResult.Failure(AuthError.SERVER)
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)
            expectNoEvents()
        }
        assertEquals(AuthError.SERVER, viewModel.uiState.value.snackbarError)

        viewModel.onIntent(RegistrationIntent.SnackbarShown)

        assertNull(viewModel.uiState.value.snackbarError)
        assertTrue(viewModel.uiState.value.isRegisterEnabled)
    }

    @Test
    fun backIntentEmitsOpenAuthAndClearsSnackbar() = runTest {
        interactor.registerResult = AuthResult.Failure(AuthError.NETWORK)
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)
            expectNoEvents()
            assertEquals(AuthError.NETWORK, viewModel.uiState.value.snackbarError)

            viewModel.onIntent(RegistrationIntent.BackClicked)
            assertEquals(RegistrationEvent.OpenAuth, awaitItem())
            assertNull(viewModel.uiState.value.snackbarError)
        }
    }

    @Test
    fun unexpectedRegisterExceptionShowsUnknownErrorAndStopsLoading() = runTest {
        interactor.registerError = IllegalStateException("unexpected")
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)
            expectNoEvents()
        }

        val state = viewModel.uiState.value
        assertEquals(AuthError.UNKNOWN, state.snackbarError)
        assertFalse(state.isLoading)
        assertTrue(state.isRegisterEnabled)
    }

    @Test
    fun inputErrorsAndVisibilityAreRestoredFromSavedState() = runTest {
        viewModel.onIntent(RegistrationIntent.EmailChanged("user@"))
        viewModel.onIntent(RegistrationIntent.PasswordChanged("123456"))
        viewModel.onIntent(RegistrationIntent.RepeatedPasswordChanged("1234567"))
        viewModel.onIntent(RegistrationIntent.TogglePasswordVisibility)
        viewModel.onIntent(RegistrationIntent.ToggleRepeatedPasswordVisibility)

        val restoredViewModel = RegistrationViewModel(savedStateHandle.copy(), interactor)
        val state = restoredViewModel.uiState.value

        assertEquals("user@", state.email)
        assertEquals("123456", state.password)
        assertEquals("1234567", state.repeatedPassword)
        assertEquals(AuthFieldError.INVALID_EMAIL, state.emailError)
        assertEquals(AuthFieldError.PASSWORD_TOO_SHORT, state.passwordError)
        assertEquals(AuthFieldError.PASSWORDS_MISMATCH, state.repeatedPasswordError)
        assertTrue(state.isEmailTouched)
        assertTrue(state.isPasswordTouched)
        assertTrue(state.isRepeatedPasswordTouched)
        assertTrue(state.isPasswordVisible)
        assertTrue(state.isRepeatedPasswordVisible)
        assertFalse(state.isLoading)
        assertFalse(state.isRegisterEnabled)
    }

    @Test
    fun emailServerErrorIsRestoredFromSavedState() = runTest {
        interactor.registerResult = AuthResult.Failure(AuthError.USER_EXISTS)
        viewModel.fillValidForm()

        viewModel.events.test {
            viewModel.onIntent(RegistrationIntent.RegisterClicked)
            expectNoEvents()
        }

        val restoredViewModel = RegistrationViewModel(savedStateHandle.copy(), interactor)
        val state = restoredViewModel.uiState.value

        assertEquals(AuthError.USER_EXISTS, state.emailServerError)
        assertEquals(EMAIL, state.email)
        assertFalse(state.isRegisterEnabled)
    }

    private fun RegistrationViewModel.fillValidForm() {
        onIntent(RegistrationIntent.EmailChanged(EMAIL))
        onIntent(RegistrationIntent.PasswordChanged(PASSWORD))
        onIntent(RegistrationIntent.RepeatedPasswordChanged(PASSWORD))
    }

    private fun SavedStateHandle.copy(): SavedStateHandle =
        SavedStateHandle(keys().associateWith { get<Any?>(it) })

    private companion object {
        const val EMAIL = "user@mail.ru"
        const val PASSWORD = "1234567"
    }
}

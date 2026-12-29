package ru.practicum.android.shoppinglist.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthError
import ru.practicum.android.shoppinglist.feature.auth.domain.AuthResult
import ru.practicum.android.shoppinglist.feature.auth.domain.interactor.AuthInteractor
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthFieldError
import ru.practicum.android.shoppinglist.feature.auth.domain.validation.AuthValidator

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val interactor = FakeAuthInteractor()
    private val savedStateHandle = SavedStateHandle()
    private val viewModel by lazy { AuthViewModel(savedStateHandle, interactor) }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateIsEmptyFormWithDisabledLogin() {
        val state = viewModel.uiState.value

        assertEquals("", state.email)
        assertEquals("", state.password)
        assertNull(state.emailError)
        assertNull(state.passwordError)
        assertFalse(state.isEmailTouched)
        assertFalse(state.isPasswordTouched)
        assertFalse(state.isLoading)
        assertNull(state.snackbarError)
        assertFalse(state.isLoginEnabled)
    }

    @Test
    fun fieldErrorsAppearAfterInputAndDisappearWhenValueBecomesValid() = runTest {
        viewModel.onIntent(AuthIntent.EmailChanged("user@"))

        val invalidEmailState = viewModel.uiState.value
        assertTrue(invalidEmailState.isEmailTouched)
        assertEquals(AuthFieldError.INVALID_EMAIL, invalidEmailState.emailError)
        assertFalse(invalidEmailState.isLoginEnabled)

        viewModel.onIntent(AuthIntent.EmailChanged(EMAIL))
        assertNull(viewModel.uiState.value.emailError)

        viewModel.onIntent(AuthIntent.PasswordChanged("123456"))
        val shortPasswordState = viewModel.uiState.value
        assertTrue(shortPasswordState.isPasswordTouched)
        assertEquals(AuthFieldError.PASSWORD_TOO_SHORT, shortPasswordState.passwordError)
        assertFalse(shortPasswordState.isLoginEnabled)

        viewModel.onIntent(AuthIntent.PasswordChanged(PASSWORD))
        assertNull(viewModel.uiState.value.passwordError)
        assertTrue(viewModel.uiState.value.isLoginEnabled)
    }

    @Test
    fun tooLongPasswordDisablesLogin() = runTest {
        viewModel.onIntent(AuthIntent.EmailChanged(EMAIL))
        viewModel.onIntent(AuthIntent.PasswordChanged("a".repeat(AuthValidator.MAX_PASSWORD_LENGTH + 1)))

        val state = viewModel.uiState.value
        assertEquals(AuthFieldError.PASSWORD_TOO_LONG, state.passwordError)
        assertFalse(state.isLoginEnabled)
    }

    @Test
    fun emailWithSurroundingSpacesIsValid() = runTest {
        viewModel.onIntent(AuthIntent.EmailChanged("  $EMAIL  "))
        viewModel.onIntent(AuthIntent.PasswordChanged(PASSWORD))

        assertNull(viewModel.uiState.value.emailError)
        assertTrue(viewModel.uiState.value.isLoginEnabled)
    }

    @Test
    fun loginSuccessEmitsOpenMainAndStopsLoading() = runTest {
        viewModel.fillValidCredentials()

        viewModel.events.test {
            viewModel.onIntent(AuthIntent.LoginClicked)

            assertEquals(AuthEvent.OpenMain, awaitItem())
            assertFalse(viewModel.uiState.value.isLoading)
        }
        assertEquals(listOf(EMAIL to PASSWORD), interactor.loginRequests)
    }

    @Test
    fun repeatedLoginDuringRequestIsIgnored() = runTest {
        val loginGate = CompletableDeferred<AuthResult>()
        interactor.loginGate = loginGate
        viewModel.fillValidCredentials()

        viewModel.events.test {
            viewModel.onIntent(AuthIntent.LoginClicked)

            assertTrue(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.isLoginEnabled)

            viewModel.onIntent(AuthIntent.LoginClicked)
            viewModel.onIntent(AuthIntent.EmailChanged("other@mail.ru"))
            assertEquals(1, interactor.loginCalls)
            assertEquals(EMAIL, viewModel.uiState.value.email)
            expectNoEvents()

            loginGate.complete(AuthResult.Success)

            assertEquals(AuthEvent.OpenMain, awaitItem())
            assertFalse(viewModel.uiState.value.isLoading)
        }
    }

    @Test
    fun invalidCredentialsShowSnackbarAndPreserveInput() = runTest {
        interactor.loginResult = AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        viewModel.fillValidCredentials()

        viewModel.events.test {
            viewModel.onIntent(AuthIntent.LoginClicked)
            expectNoEvents()

            val state = viewModel.uiState.value
            assertEquals(AuthError.INVALID_CREDENTIALS, state.snackbarError)
            assertEquals(EMAIL, state.email)
            assertEquals(PASSWORD, state.password)
            assertFalse(state.isLoading)
            assertTrue(state.isLoginEnabled)
        }
    }

    @Test
    fun networkAndServerErrorsShowSnackbarAndKeepInput() = runTest {
        listOf(AuthError.NETWORK, AuthError.SERVER, AuthError.UNKNOWN).forEach { error ->
            interactor.loginResult = AuthResult.Failure(error)
            viewModel.fillValidCredentials()

            viewModel.events.test {
                viewModel.onIntent(AuthIntent.LoginClicked)
                expectNoEvents()

                val state = viewModel.uiState.value
                assertEquals(error, state.snackbarError)
                assertEquals(EMAIL, state.email)
                assertEquals(PASSWORD, state.password)
                assertFalse(state.isLoading)
            }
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
            interactor.loginResult = AuthResult.Failure(authError)
            viewModel.fillValidCredentials()

            viewModel.events.test {
                viewModel.onIntent(AuthIntent.LoginClicked)
                expectNoEvents()

                val state = viewModel.uiState.value
                when (fieldError) {
                    AuthFieldError.INVALID_EMAIL -> assertEquals(fieldError, state.emailError)
                    AuthFieldError.PASSWORD_TOO_SHORT,
                    AuthFieldError.PASSWORD_TOO_LONG -> assertEquals(fieldError, state.passwordError)

                    AuthFieldError.PASSWORDS_MISMATCH -> error("Unexpected field error")
                }
                assertNull(state.snackbarError)
                assertFalse(state.isLoading)
                assertFalse(state.isLoginEnabled)
            }
        }
    }

    @Test
    fun editingFieldClearsSnackbarError() = runTest {
        interactor.loginResult = AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        viewModel.fillValidCredentials()

        viewModel.events.test {
            viewModel.onIntent(AuthIntent.LoginClicked)
            expectNoEvents()
            assertEquals(AuthError.INVALID_CREDENTIALS, viewModel.uiState.value.snackbarError)

            viewModel.onIntent(AuthIntent.EmailChanged(EMAIL))

            assertNull(viewModel.uiState.value.snackbarError)
        }
    }

    @Test
    fun snackbarShownClearsSnackbarError() = runTest {
        interactor.loginResult = AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        viewModel.fillValidCredentials()

        viewModel.events.test {
            viewModel.onIntent(AuthIntent.LoginClicked)
            expectNoEvents()
        }
        assertEquals(AuthError.INVALID_CREDENTIALS, viewModel.uiState.value.snackbarError)

        viewModel.onIntent(AuthIntent.SnackbarShown)

        assertNull(viewModel.uiState.value.snackbarError)
        assertTrue(viewModel.uiState.value.isLoginEnabled)
    }

    @Test
    fun registrationAndRecoveryIntentsEmitEvents() = runTest {
        viewModel.events.test {
            viewModel.onIntent(AuthIntent.OpenRegistration)
            assertEquals(AuthEvent.OpenRegistration, awaitItem())

            viewModel.onIntent(AuthIntent.OpenRecovery)
            assertEquals(AuthEvent.OpenRecovery, awaitItem())
        }
    }

    @Test
    fun navigationClearsSnackbarErrorForRegistrationAndRecovery() = runTest {
        interactor.loginResult = AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        viewModel.fillValidCredentials()

        viewModel.events.test {
            viewModel.onIntent(AuthIntent.LoginClicked)
            expectNoEvents()
            assertEquals(AuthError.INVALID_CREDENTIALS, viewModel.uiState.value.snackbarError)

            viewModel.onIntent(AuthIntent.OpenRegistration)
            assertEquals(AuthEvent.OpenRegistration, awaitItem())
            assertNull(viewModel.uiState.value.snackbarError)

            viewModel.onIntent(AuthIntent.LoginClicked)
            expectNoEvents()
            assertEquals(AuthError.INVALID_CREDENTIALS, viewModel.uiState.value.snackbarError)

            viewModel.onIntent(AuthIntent.OpenRecovery)
            assertEquals(AuthEvent.OpenRecovery, awaitItem())
            assertNull(viewModel.uiState.value.snackbarError)
        }
    }

    @Test
    fun unexpectedLoginExceptionShowsUnknownErrorAndStopsLoading() = runTest {
        interactor.loginError = IllegalStateException("unexpected")
        viewModel.fillValidCredentials()

        viewModel.events.test {
            viewModel.onIntent(AuthIntent.LoginClicked)
            expectNoEvents()
        }

        val state = viewModel.uiState.value
        assertEquals(AuthError.UNKNOWN, state.snackbarError)
        assertFalse(state.isLoading)
        assertTrue(state.isLoginEnabled)
    }

    @Test
    fun inputErrorsAndPasswordVisibilityAreRestoredFromSavedState() = runTest {
        viewModel.onIntent(AuthIntent.EmailChanged("user@"))
        viewModel.onIntent(AuthIntent.PasswordChanged("123456"))
        viewModel.onIntent(AuthIntent.TogglePasswordVisibility)

        val restoredViewModel = AuthViewModel(savedStateHandle.copy(), interactor)
        val state = restoredViewModel.uiState.value

        assertEquals("user@", state.email)
        assertEquals("123456", state.password)
        assertEquals(AuthFieldError.INVALID_EMAIL, state.emailError)
        assertEquals(AuthFieldError.PASSWORD_TOO_SHORT, state.passwordError)
        assertTrue(state.isEmailTouched)
        assertTrue(state.isPasswordTouched)
        assertTrue(state.isPasswordVisible)
        assertFalse(state.isLoading)
        assertFalse(state.isLoginEnabled)
    }

    private fun AuthViewModel.fillValidCredentials() {
        onIntent(AuthIntent.EmailChanged(EMAIL))
        onIntent(AuthIntent.PasswordChanged(PASSWORD))
    }

    private fun SavedStateHandle.copy(): SavedStateHandle =
        SavedStateHandle(keys().associateWith { get<Any?>(it) })

    private class FakeAuthInteractor : AuthInteractor {
        var loginResult: AuthResult = AuthResult.Success
        var loginGate: CompletableDeferred<AuthResult>? = null
        var loginError: Throwable? = null
        var loginCalls = 0

        val loginRequests = mutableListOf<Pair<String, String>>()

        override suspend fun login(email: String, password: String): AuthResult {
            loginCalls++
            loginRequests += email to password
            loginError?.let { throw it }
            return loginGate?.await() ?: loginResult
        }

        override suspend fun register(email: String, password: String): AuthResult =
            error("register is not expected in AuthViewModel tests")

        override suspend fun recoverPassword(email: String): AuthResult =
            error("recoverPassword is not expected in AuthViewModel tests")
    }

    private companion object {
        const val EMAIL = "user@mail.ru"
        const val PASSWORD = "1234567"
    }
}

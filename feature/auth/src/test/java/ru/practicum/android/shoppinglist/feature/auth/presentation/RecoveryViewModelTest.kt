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

@OptIn(ExperimentalCoroutinesApi::class)
class RecoveryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val interactor = FakeAuthInteractor()
    private val savedStateHandle = SavedStateHandle()
    private val viewModel by lazy { RecoveryViewModel(savedStateHandle, interactor) }

    @Test
    fun initialStateIsEmptyFormWithDisabledSend() {
        val state = viewModel.uiState.value

        assertEquals("", state.email)
        assertNull(state.emailError)
        assertFalse(state.isEmailTouched)
        assertFalse(state.isLoading)
        assertFalse(state.isEmailSent)
        assertNull(state.snackbarError)
        assertFalse(state.isSendEnabled)
    }

    @Test
    fun emailErrorAppearsAfterInputAndDisappearsWhenValueBecomesValid() = runTest {
        viewModel.onIntent(RecoveryIntent.EmailChanged("user@"))
        assertTrue(viewModel.uiState.value.isEmailTouched)
        assertEquals(AuthFieldError.INVALID_EMAIL, viewModel.uiState.value.emailError)
        assertFalse(viewModel.uiState.value.isSendEnabled)

        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))
        assertNull(viewModel.uiState.value.emailError)
        assertTrue(viewModel.uiState.value.isSendEnabled)
    }

    @Test
    fun emailWithSurroundingSpacesIsValid() = runTest {
        viewModel.onIntent(RecoveryIntent.EmailChanged("  $EMAIL  "))

        assertNull(viewModel.uiState.value.emailError)
        assertTrue(viewModel.uiState.value.isSendEnabled)
    }

    @Test
    fun sendSuccessShowsNeutralMessageAndStaysOnScreen() = runTest {
        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))

        viewModel.events.test {
            viewModel.onIntent(RecoveryIntent.SendClicked)
            expectNoEvents()
        }

        val state = viewModel.uiState.value
        assertTrue(state.isEmailSent)
        assertFalse(state.isLoading)
        assertFalse(state.isSendEnabled)
        assertEquals(EMAIL, state.email)
        assertEquals(listOf(EMAIL), interactor.recoverPasswordRequests)
    }

    @Test
    fun repeatedSendDuringRequestIsIgnored() = runTest {
        val gate = CompletableDeferred<AuthResult>()
        interactor.recoverPasswordGate = gate
        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))

        viewModel.events.test {
            viewModel.onIntent(RecoveryIntent.SendClicked)

            assertTrue(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.isSendEnabled)

            viewModel.onIntent(RecoveryIntent.SendClicked)
            viewModel.onIntent(RecoveryIntent.EmailChanged("other@mail.ru"))
            assertEquals(1, interactor.recoverPasswordCalls)
            assertEquals(EMAIL, viewModel.uiState.value.email)
            expectNoEvents()

            gate.complete(AuthResult.Success)

            assertTrue(viewModel.uiState.value.isEmailSent)
            assertFalse(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.isSendEnabled)
            expectNoEvents()
        }
    }

    @Test
    fun invalidEmailResponseIsShownUnderEmailAndPreservesInput() = runTest {
        interactor.recoverPasswordResult = AuthResult.Failure(AuthError.INVALID_EMAIL)
        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))

        viewModel.events.test {
            viewModel.onIntent(RecoveryIntent.SendClicked)
            expectNoEvents()
        }

        val state = viewModel.uiState.value
        assertEquals(AuthFieldError.INVALID_EMAIL, state.emailError)
        assertNull(state.snackbarError)
        assertFalse(state.isEmailSent)
        assertFalse(state.isLoading)
        assertFalse(state.isSendEnabled)
        assertEquals(EMAIL, state.email)

        viewModel.onIntent(RecoveryIntent.EmailChanged("new@mail.ru"))
        assertNull(viewModel.uiState.value.emailError)
        assertTrue(viewModel.uiState.value.isSendEnabled)
    }

    @Test
    fun networkAndServerErrorsShowSnackbarAndKeepInput() = runTest {
        listOf(AuthError.NETWORK, AuthError.SERVER, AuthError.UNKNOWN).forEach { error ->
            interactor.recoverPasswordResult = AuthResult.Failure(error)
            viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))

            viewModel.events.test {
                viewModel.onIntent(RecoveryIntent.SendClicked)
                expectNoEvents()
            }

            val state = viewModel.uiState.value
            assertEquals(error, state.snackbarError)
            assertEquals(EMAIL, state.email)
            assertFalse(state.isEmailSent)
            assertFalse(state.isLoading)
        }
    }

    @Test
    fun successDisablesSendUntilEmailChanges() = runTest {
        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))
        viewModel.onIntent(RecoveryIntent.SendClicked)

        assertTrue(viewModel.uiState.value.isEmailSent)
        assertFalse(viewModel.uiState.value.isSendEnabled)

        viewModel.onIntent(RecoveryIntent.SendClicked)
        assertEquals(1, interactor.recoverPasswordCalls)

        viewModel.onIntent(RecoveryIntent.EmailChanged("other@mail.ru"))
        assertFalse(viewModel.uiState.value.isEmailSent)
        assertTrue(viewModel.uiState.value.isSendEnabled)
    }

    @Test
    fun editingFieldClearsSnackbar() = runTest {
        interactor.recoverPasswordResult = AuthResult.Failure(AuthError.NETWORK)
        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))
        viewModel.onIntent(RecoveryIntent.SendClicked)
        assertEquals(AuthError.NETWORK, viewModel.uiState.value.snackbarError)

        viewModel.onIntent(RecoveryIntent.EmailChanged("other@mail.ru"))
        assertNull(viewModel.uiState.value.snackbarError)
    }

    @Test
    fun snackbarShownClearsSnackbarError() = runTest {
        interactor.recoverPasswordResult = AuthResult.Failure(AuthError.SERVER)
        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))

        viewModel.events.test {
            viewModel.onIntent(RecoveryIntent.SendClicked)
            expectNoEvents()
        }
        assertEquals(AuthError.SERVER, viewModel.uiState.value.snackbarError)

        viewModel.onIntent(RecoveryIntent.SnackbarShown)

        assertNull(viewModel.uiState.value.snackbarError)
        assertTrue(viewModel.uiState.value.isSendEnabled)
    }

    @Test
    fun backIntentEmitsOpenAuthAndClearsSnackbar() = runTest {
        interactor.recoverPasswordResult = AuthResult.Failure(AuthError.NETWORK)
        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))

        viewModel.events.test {
            viewModel.onIntent(RecoveryIntent.SendClicked)
            expectNoEvents()
            assertEquals(AuthError.NETWORK, viewModel.uiState.value.snackbarError)

            viewModel.onIntent(RecoveryIntent.BackClicked)
            assertEquals(RecoveryEvent.OpenAuth, awaitItem())
            assertNull(viewModel.uiState.value.snackbarError)
        }
    }

    @Test
    fun unexpectedRecoveryExceptionShowsUnknownErrorAndStopsLoading() = runTest {
        interactor.recoverPasswordError = IllegalStateException("unexpected")
        viewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))

        viewModel.events.test {
            viewModel.onIntent(RecoveryIntent.SendClicked)
            expectNoEvents()
        }

        val state = viewModel.uiState.value
        assertEquals(AuthError.UNKNOWN, state.snackbarError)
        assertFalse(state.isLoading)
        assertTrue(state.isSendEnabled)
    }

    @Test
    fun inputErrorAndSentMessageAreRestoredFromSavedState() = runTest {
        viewModel.onIntent(RecoveryIntent.EmailChanged("user@"))

        val restoredInvalidViewModel = RecoveryViewModel(savedStateHandle.copy(), interactor)
        val invalidState = restoredInvalidViewModel.uiState.value

        assertEquals("user@", invalidState.email)
        assertEquals(AuthFieldError.INVALID_EMAIL, invalidState.emailError)
        assertTrue(invalidState.isEmailTouched)
        assertFalse(invalidState.isSendEnabled)

        restoredInvalidViewModel.onIntent(RecoveryIntent.EmailChanged(EMAIL))
        restoredInvalidViewModel.onIntent(RecoveryIntent.SendClicked)

        val restoredSentViewModel = RecoveryViewModel(savedStateHandle.copy(), interactor)
        val sentState = restoredSentViewModel.uiState.value

        assertEquals(EMAIL, sentState.email)
        assertNull(sentState.emailError)
        assertTrue(sentState.isEmailSent)
        assertFalse(sentState.isSendEnabled)
    }

    private fun SavedStateHandle.copy(): SavedStateHandle =
        SavedStateHandle(keys().associateWith { get<Any?>(it) })

    private companion object {
        const val EMAIL = "user@mail.ru"
    }
}

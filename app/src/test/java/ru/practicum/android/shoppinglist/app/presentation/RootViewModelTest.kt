package ru.practicum.android.shoppinglist.app.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.core.auth.domain.AuthTokens
import ru.practicum.android.shoppinglist.core.auth.domain.SessionChecker
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsInteractor
import ru.practicum.android.shoppinglist.core.model.ThemeMode

@OptIn(ExperimentalCoroutinesApi::class)
class RootViewModelTest {

    private val savedStateHandle = SavedStateHandle()
    private val settings = FakeSettingsInteractor()
    private val session = FakeSessionInteractor()
    private val checker = FakeSessionChecker()
    private val authorized = SessionState.Authorized(accessToken = "access", refreshToken = "refresh", userId = 1)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsWithOnboardingOnFirstLaunch() = runTest {
        assertEquals(ready(RootSection.ONBOARDING), createViewModel().uiState.value)
    }

    @Test
    fun startsWithAuthWhenNoSession() = runTest {
        settings.onboardingShown.value = true

        assertEquals(ready(RootSection.AUTH), createViewModel().uiState.value)
    }

    @Test
    fun startsWithListsWhenSessionExists() = runTest {
        settings.onboardingShown.value = true
        session.state.value = authorized

        assertEquals(ready(RootSection.LISTS), createViewModel().uiState.value)
    }

    @Test
    fun staysLoadingUntilSessionIsRestored() = runTest {
        settings.onboardingShown.value = true
        session.state.value = null
        val viewModel = createViewModel()

        assertEquals(RootUiState.Loading, viewModel.uiState.value)

        session.state.value = authorized
        assertEquals(ready(RootSection.LISTS), viewModel.uiState.value)
    }

    @Test
    fun keepsStartSectionWhenOnboardingFlagChanges() = runTest {
        val viewModel = createViewModel()

        settings.setOnboardingShown()

        assertEquals(ready(RootSection.ONBOARDING), viewModel.uiState.value)
    }

    @Test
    fun keepsStartSectionWhenSessionChanges() = runTest {
        settings.onboardingShown.value = true
        val viewModel = createViewModel()

        session.state.value = authorized
        viewModel.onSectionOpened(RootSection.LISTS)
        assertEquals(ready(RootSection.AUTH), viewModel.uiState.value)

        session.state.value = SessionState.Unauthorized
        assertEquals(ready(RootSection.AUTH), viewModel.uiState.value)
    }

    @Test
    fun followsThemeChanges() = runTest {
        val viewModel = createViewModel()

        settings.switchThemeMode()

        assertEquals(ready(RootSection.ONBOARDING, themeMode = ThemeMode.DARK), viewModel.uiState.value)
    }

    @Test
    fun keepsBackStackAfterProcessDeathWhenSectionMatchesSession() = runTest {
        settings.onboardingShown.value = true
        createViewModel().onSectionOpened(RootSection.LISTS)
        session.state.value = authorized

        assertEquals(ready(RootSection.LISTS), createViewModel().uiState.value)
    }

    @Test
    fun dropsAuthBackStackWhenLoginFinishedBeforeProcessDeath() = runTest {
        settings.onboardingShown.value = true
        createViewModel().onSectionOpened(RootSection.AUTH)
        session.state.value = authorized

        val viewModel = createViewModel()
        assertEquals(ready(RootSection.LISTS, backStackId = 1), viewModel.uiState.value)

        // Новый стек дальше восстанавливается под тем же номером
        viewModel.onSectionOpened(RootSection.LISTS)
        assertEquals(ready(RootSection.LISTS, backStackId = 1), createViewModel().uiState.value)
    }

    @Test
    fun dropsListsBackStackWhenSessionIsLost() = runTest {
        settings.onboardingShown.value = true
        createViewModel().onSectionOpened(RootSection.LISTS)

        assertEquals(ready(RootSection.AUTH, backStackId = 1), createViewModel().uiState.value)
    }

    @Test
    fun logoutEndsSessionAndOpensAuth() = runTest {
        settings.onboardingShown.value = true
        session.state.value = authorized
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.onLogout()

            assertEquals(RootEvent.OpenAuth(isSessionExpired = false), awaitItem())
            assertEquals(SessionState.Unauthorized, session.state.value)
            // NavHost не пересоздаётся, настройки остаются
            assertEquals(ready(RootSection.LISTS), viewModel.uiState.value)
            assertEquals(true, settings.onboardingShown.value)
        }
    }

    @Test
    fun failedLogoutShowsErrorAndCanBeRepeated() = runTest {
        session.state.value = authorized
        session.logoutError = IOException()
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.onLogout()
            assertEquals(RootEvent.ShowLogoutError, awaitItem())
            assertEquals(authorized, session.state.value)

            session.logoutError = null
            viewModel.onLogout()
            assertEquals(RootEvent.OpenAuth(isSessionExpired = false), awaitItem())
        }
    }

    @Test
    fun startWithoutSessionLoginAndTokenRefreshDoNotOpenAuth() = runTest {
        val viewModel = createViewModel()

        viewModel.events.test {
            session.state.value = authorized
            session.state.value = authorized.copy(accessToken = "new")
            expectNoEvents()
        }
    }

    @Test
    fun expiredSessionOpensAuthWithMessageEveryTime() = runTest {
        session.state.value = authorized
        val viewModel = createViewModel()

        viewModel.events.test {
            repeat(2) {
                checker.onCheck = { session.state.value = SessionState.Unauthorized }
                viewModel.onListsVisible()
                assertEquals(RootEvent.OpenAuth(isSessionExpired = true), awaitItem())

                session.state.value = authorized
            }
            expectNoEvents()
        }
    }

    @Test
    fun expirationAfterLogoutIsNotTakenForLogout() = runTest {
        session.state.value = authorized
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.onLogout()
            assertEquals(RootEvent.OpenAuth(isSessionExpired = false), awaitItem())
            // Сессии уже нет, повторный выход ничего не меняет
            viewModel.onLogout()

            session.state.value = authorized
            session.state.value = SessionState.Unauthorized
            assertEquals(RootEvent.OpenAuth(isSessionExpired = true), awaitItem())
        }
    }

    @Test
    fun expirationAfterFailedLogoutShowsMessage() = runTest {
        session.state.value = authorized
        session.logoutError = IOException()
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.onLogout()
            assertEquals(RootEvent.ShowLogoutError, awaitItem())

            session.state.value = SessionState.Unauthorized
            assertEquals(RootEvent.OpenAuth(isSessionExpired = true), awaitItem())
        }
    }

    @Test
    fun startDoesNotWaitForSessionCheck() = runTest {
        settings.onboardingShown.value = true
        session.state.value = authorized
        checker.onCheck = { CompletableDeferred<Unit>().await() }
        val viewModel = createViewModel()

        assertEquals(ready(RootSection.LISTS), viewModel.uiState.value)
        assertEquals(0, checker.checks)

        viewModel.onListsVisible()
        assertEquals(1, checker.checks)
        assertEquals(ready(RootSection.LISTS), viewModel.uiState.value)
    }

    @Test
    fun sessionChecksDoNotOverlap() = runTest {
        val answer = CompletableDeferred<Unit>()
        checker.onCheck = { answer.await() }
        val viewModel = createViewModel()

        viewModel.onListsVisible()
        viewModel.onListsVisible()
        assertEquals(1, checker.checks)

        answer.complete(Unit)
        viewModel.onListsVisible()
        assertEquals(2, checker.checks)
    }

    private fun createViewModel() = RootViewModel(savedStateHandle, settings, session, checker)

    private fun ready(
        startSection: RootSection,
        backStackId: Int = 0,
        themeMode: ThemeMode = ThemeMode.LIGHT,
    ) = RootUiState.Ready(startSection = startSection, backStackId = backStackId, themeMode = themeMode)

    /** null - сессия ещё не восстановлена. */
    private class FakeSessionInteractor : AuthSessionInteractor {
        val state = MutableStateFlow<SessionState?>(SessionState.Unauthorized)
        var logoutError: Throwable? = null

        override fun observeSession(): Flow<SessionState> = state.filterNotNull()

        override suspend fun onLoginSuccess(tokens: AuthTokens, userId: Long) = Unit

        override suspend fun onTokensRefreshed(tokens: AuthTokens) = Unit

        override suspend fun logout() {
            logoutError?.let { throw it }
            state.value = SessionState.Unauthorized
        }

        override suspend fun onSessionExpired() = Unit
    }

    private class FakeSessionChecker : SessionChecker {
        var checks = 0
        var onCheck: suspend () -> Unit = {}

        override suspend fun checkSession() {
            checks++
            onCheck()
        }
    }

    private class FakeSettingsInteractor : SettingsInteractor {
        val themeMode = MutableStateFlow(ThemeMode.LIGHT)
        val onboardingShown = MutableStateFlow(false)

        override fun observeThemeMode(): Flow<ThemeMode> = themeMode

        override suspend fun switchThemeMode() {
            themeMode.value = if (themeMode.value == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
        }

        override fun observeOnboardingShown(): Flow<Boolean> = onboardingShown

        override suspend fun setOnboardingShown() {
            onboardingShown.value = true
        }
    }
}

package ru.practicum.android.shoppinglist.app.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsInteractor
import ru.practicum.android.shoppinglist.core.model.ThemeMode

@OptIn(ExperimentalCoroutinesApi::class)
class RootViewModelTest {

    private val interactor = FakeSettingsInteractor()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun showsOnboardingOnFirstLaunch() = runTest {
        val viewModel = RootViewModel(interactor)

        assertEquals(RootUiState.Ready(showOnboarding = true, themeMode = ThemeMode.LIGHT), viewModel.uiState.value)
    }

    @Test
    fun skipsOnboardingWhenShown() = runTest {
        interactor.onboardingShown.value = true

        val viewModel = RootViewModel(interactor)

        assertEquals(RootUiState.Ready(showOnboarding = false, themeMode = ThemeMode.LIGHT), viewModel.uiState.value)
    }

    @Test
    fun onboardingFinishSavesFlagAndKeepsStartScreen() = runTest {
        val viewModel = RootViewModel(interactor)

        viewModel.onOnboardingFinish()

        assertTrue(interactor.onboardingShown.value)
        assertEquals(RootUiState.Ready(showOnboarding = true, themeMode = ThemeMode.LIGHT), viewModel.uiState.value)
    }

    @Test
    fun followsThemeChanges() = runTest {
        val viewModel = RootViewModel(interactor)

        interactor.switchThemeMode()

        assertEquals(RootUiState.Ready(showOnboarding = true, themeMode = ThemeMode.DARK), viewModel.uiState.value)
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

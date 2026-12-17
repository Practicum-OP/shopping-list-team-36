package ru.practicum.android.shoppinglist.feature.onboarding.presentation

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsInteractor
import ru.practicum.android.shoppinglist.core.model.ThemeMode
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val interactor = FakeSettingsInteractor()
    private val viewModel by lazy { OnboardingViewModel(interactor) }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startSavesFlagThenFinishes() = runTest {
        viewModel.events.test {
            viewModel.onIntent(OnboardingIntent.Start)

            assertEquals(OnboardingEvent.Finished, awaitItem())
            assertTrue(interactor.onboardingShown.value)
        }
    }

    @Test
    fun finishesOnlyAfterSaveCompletes() = runTest {
        val saveGate = CompletableDeferred<Unit>()
        interactor.saveGate = saveGate

        viewModel.events.test {
            viewModel.onIntent(OnboardingIntent.Start)
            expectNoEvents()
            assertTrue(viewModel.uiState.value.isFinishing)

            saveGate.complete(Unit)

            assertEquals(OnboardingEvent.Finished, awaitItem())
        }
    }

    @Test
    fun repeatedStartSavesOnce() = runTest {
        val saveGate = CompletableDeferred<Unit>()
        interactor.saveGate = saveGate

        viewModel.events.test {
            viewModel.onIntent(OnboardingIntent.Start)
            viewModel.onIntent(OnboardingIntent.Start)
            saveGate.complete(Unit)

            assertEquals(OnboardingEvent.Finished, awaitItem())
            expectNoEvents()
        }
        assertEquals(1, interactor.saveCalls)
    }

    @Test
    fun saveErrorDoesNotFinishAndAllowsRetry() = runTest {
        interactor.saveError = IOException("disk full")

        viewModel.events.test {
            viewModel.onIntent(OnboardingIntent.Start)
            expectNoEvents()
            assertFalse(viewModel.uiState.value.isFinishing)
            assertFalse(interactor.onboardingShown.value)
            interactor.saveError = null
            viewModel.onIntent(OnboardingIntent.Start)
            assertEquals(OnboardingEvent.Finished, awaitItem())
            assertTrue(interactor.onboardingShown.value)
        }
    }

    private class FakeSettingsInteractor : SettingsInteractor {
        val onboardingShown = MutableStateFlow(false)
        var saveGate: CompletableDeferred<Unit>? = null
        var saveError: IOException? = null
        var saveCalls = 0

        override fun observeThemeMode(): Flow<ThemeMode> = MutableStateFlow(ThemeMode.LIGHT)

        override suspend fun switchThemeMode() = Unit

        override fun observeOnboardingShown(): Flow<Boolean> = onboardingShown

        override suspend fun setOnboardingShown() {
            saveCalls++
            saveGate?.await()
            saveError?.let { throw it }
            onboardingShown.value = true
        }
    }
}

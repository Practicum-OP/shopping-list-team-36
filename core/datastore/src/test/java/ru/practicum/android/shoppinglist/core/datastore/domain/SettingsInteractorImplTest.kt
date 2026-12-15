package ru.practicum.android.shoppinglist.core.datastore.domain

import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.practicum.android.shoppinglist.core.model.ThemeMode

class SettingsInteractorImplTest {

    private val repository = FakeSettingsRepository()
    private val interactor = SettingsInteractorImpl(repository)

    @Test
    fun switchesLightToDark() = runTest {
        interactor.switchThemeMode()

        assertEquals(ThemeMode.DARK, repository.themeMode.value)
    }

    @Test
    fun switchesDarkToLight() = runTest {
        repository.themeMode.value = ThemeMode.DARK

        interactor.switchThemeMode()

        assertEquals(ThemeMode.LIGHT, repository.themeMode.value)
    }

    @Test
    fun observesThemeChanges() = runTest {
        interactor.observeThemeMode().test {
            assertEquals(ThemeMode.LIGHT, awaitItem())
            interactor.switchThemeMode()
            assertEquals(ThemeMode.DARK, awaitItem())
        }
    }

    @Test
    fun onboardingShownAfterMark() = runTest {
        interactor.observeOnboardingShown().test {
            assertFalse(awaitItem())
            interactor.setOnboardingShown()
            assertTrue(awaitItem())
        }
    }

    private class FakeSettingsRepository : SettingsRepository {
        val themeMode = MutableStateFlow(ThemeMode.LIGHT)
        val onboardingShown = MutableStateFlow(false)

        override fun observeThemeMode(): Flow<ThemeMode> = themeMode

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            this.themeMode.value = themeMode
        }

        override fun observeOnboardingShown(): Flow<Boolean> = onboardingShown

        override suspend fun setOnboardingShown() {
            onboardingShown.value = true
        }
    }
}

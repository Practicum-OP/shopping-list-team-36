package ru.practicum.android.shoppinglist.core.datastore.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.cash.turbine.test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsDataStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val file: File
        get() = File(tempFolder.root, FILE_NAME)

    private fun settings(scope: CoroutineScope) =
        SettingsDataStore(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))

    @Test
    fun defaultsWhenNothingSaved() = runTest {
        val settings = settings(backgroundScope)

        assertFalse(settings.onboardingShown.first())
        assertNull(settings.themeMode.first())
    }

    @Test
    fun onboardingShownIsSaved() = runTest {
        val settings = settings(backgroundScope)

        settings.onboardingShown.test {
            assertFalse(awaitItem())
            settings.setOnboardingShown()
            assertTrue(awaitItem())
        }
    }

    @Test
    fun themeModeIsSaved() = runTest {
        val settings = settings(backgroundScope)

        settings.themeMode.test {
            assertNull(awaitItem())
            settings.setThemeMode(DARK)
            assertEquals(DARK, awaitItem())
        }
    }

    @Test
    fun valuesSurviveRecreation() = runTest {
        val firstJob = Job()
        val first = settings(CoroutineScope(firstJob + StandardTestDispatcher(testScheduler)))
        first.setOnboardingShown()
        first.setThemeMode(DARK)
        firstJob.cancelAndJoin()

        val second = settings(backgroundScope)

        assertTrue(second.onboardingShown.first())
        assertEquals(DARK, second.themeMode.first())
    }

    private companion object {
        const val FILE_NAME = "settings.preferences_pb"
        const val DARK = "DARK"
    }
}

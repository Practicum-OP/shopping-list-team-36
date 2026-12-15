package ru.practicum.android.shoppinglist.core.datastore.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ru.practicum.android.shoppinglist.core.model.ThemeMode
import java.io.File

class SettingsRepositoryImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun dataStore(scope: CoroutineScope) = SettingsDataStore(
        PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.root, "settings.preferences_pb") },
        ),
    )

    @Test
    fun lightThemeByDefault() = runTest {
        val repository = SettingsRepositoryImpl(dataStore(backgroundScope))

        assertEquals(ThemeMode.LIGHT, repository.observeThemeMode().first())
    }

    @Test
    fun savedThemeIsRead() = runTest {
        val repository = SettingsRepositoryImpl(dataStore(backgroundScope))

        repository.setThemeMode(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, repository.observeThemeMode().first())
    }

    @Test
    fun unknownThemeFallsBackToLight() = runTest {
        val dataStore = dataStore(backgroundScope)
        val repository = SettingsRepositoryImpl(dataStore)

        dataStore.setThemeMode("SYSTEM")

        assertEquals(ThemeMode.LIGHT, repository.observeThemeMode().first())
    }
}

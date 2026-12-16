package ru.practicum.android.shoppinglist.core.datastore.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsRepository
import ru.practicum.android.shoppinglist.core.model.ThemeMode

internal class SettingsRepositoryImpl(
    private val dataStore: SettingsDataStore,
) : SettingsRepository {

    override fun observeThemeMode(): Flow<ThemeMode> = dataStore.themeMode.map { saved ->
        ThemeMode.entries.firstOrNull { it.name == saved } ?: DEFAULT_THEME_MODE
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.setThemeMode(themeMode.name)
    }

    override fun observeOnboardingShown(): Flow<Boolean> = dataStore.onboardingShown

    override suspend fun setOnboardingShown() {
        dataStore.setOnboardingShown()
    }

    private companion object {
        val DEFAULT_THEME_MODE = ThemeMode.LIGHT
    }
}

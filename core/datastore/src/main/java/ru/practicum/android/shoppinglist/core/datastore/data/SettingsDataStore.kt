package ru.practicum.android.shoppinglist.core.datastore.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

internal class SettingsDataStore(private val dataStore: DataStore<Preferences>) {

    private val preferences: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val onboardingShown: Flow<Boolean> = preferences
        .map { it[ONBOARDING_SHOWN] ?: false }
        .distinctUntilChanged()

    val themeMode: Flow<String?> = preferences
        .map { it[THEME_MODE] }
        .distinctUntilChanged()

    suspend fun setOnboardingShown() {
        dataStore.edit { it[ONBOARDING_SHOWN] = true }
    }

    suspend fun setThemeMode(themeMode: String) {
        dataStore.edit { it[THEME_MODE] = themeMode }
    }

    private companion object {
        val ONBOARDING_SHOWN = booleanPreferencesKey("onboarding_shown")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }
}

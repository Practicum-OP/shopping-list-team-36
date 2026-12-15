package ru.practicum.android.shoppinglist.core.datastore.domain

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.ThemeMode

interface SettingsRepository {
    fun observeThemeMode(): Flow<ThemeMode>
    suspend fun setThemeMode(themeMode: ThemeMode)
    fun observeOnboardingShown(): Flow<Boolean>
    suspend fun setOnboardingShown()
}

package ru.practicum.android.shoppinglist.core.datastore.domain

import kotlinx.coroutines.flow.Flow
import ru.practicum.android.shoppinglist.core.model.ThemeMode

interface SettingsInteractor {
    fun observeThemeMode(): Flow<ThemeMode>
    suspend fun switchThemeMode()
    fun observeOnboardingShown(): Flow<Boolean>
    suspend fun setOnboardingShown()
}

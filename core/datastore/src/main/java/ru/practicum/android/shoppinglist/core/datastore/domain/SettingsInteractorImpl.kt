package ru.practicum.android.shoppinglist.core.datastore.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import ru.practicum.android.shoppinglist.core.model.ThemeMode

internal class SettingsInteractorImpl(
    private val repository: SettingsRepository,
) : SettingsInteractor {

    override fun observeThemeMode(): Flow<ThemeMode> = repository.observeThemeMode()

    override suspend fun switchThemeMode() {
        val next = when (repository.observeThemeMode().first()) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
        }
        repository.setThemeMode(next)
    }

    override fun observeOnboardingShown(): Flow<Boolean> = repository.observeOnboardingShown()

    override suspend fun setOnboardingShown() {
        repository.setOnboardingShown()
    }
}

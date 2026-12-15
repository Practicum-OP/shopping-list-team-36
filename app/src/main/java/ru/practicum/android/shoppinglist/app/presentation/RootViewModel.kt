package ru.practicum.android.shoppinglist.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsInteractor

class RootViewModel(
    private val settingsInteractor: SettingsInteractor,
) : ViewModel() {

    val uiState: StateFlow<RootUiState> = flow {
        val showOnboarding = !settingsInteractor.observeOnboardingShown().first()
        emitAll(
            settingsInteractor.observeThemeMode().map { themeMode ->
                RootUiState.Ready(showOnboarding = showOnboarding, themeMode = themeMode)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RootUiState.Loading)

    fun onOnboardingFinish() {
        viewModelScope.launch {
            settingsInteractor.setOnboardingShown()
        }
    }
}

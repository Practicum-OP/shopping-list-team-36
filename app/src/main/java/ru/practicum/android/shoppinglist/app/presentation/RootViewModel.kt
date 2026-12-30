package ru.practicum.android.shoppinglist.app.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.practicum.android.shoppinglist.core.auth.domain.AuthSessionInteractor
import ru.practicum.android.shoppinglist.core.auth.domain.SessionState
import ru.practicum.android.shoppinglist.core.datastore.domain.SettingsInteractor

class RootViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val settingsInteractor: SettingsInteractor,
    private val sessionInteractor: AuthSessionInteractor,
) : ViewModel() {

    val uiState: StateFlow<RootUiState> = flow {
        val startSection = resolveStartSection()
        val backStackId = resolveBackStackId(startSection)
        emitAll(
            settingsInteractor.observeThemeMode().map { themeMode ->
                RootUiState.Ready(startSection = startSection, backStackId = backStackId, themeMode = themeMode)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RootUiState.Loading)

    /** Запоминает открытый раздел, чтобы после process death сверить его с сессией. */
    fun onSectionOpened(section: RootSection) {
        savedStateHandle[KEY_SECTION] = section.name
    }

    private suspend fun resolveStartSection(): RootSection = when {
        !settingsInteractor.observeOnboardingShown().first() -> RootSection.ONBOARDING
        sessionInteractor.observeSession().first() is SessionState.Authorized -> RootSection.LISTS
        else -> RootSection.AUTH
    }

    /**
     * После process death back stack восстанавливается сам, но может не совпасть с сессией: например,
     * вход завершился в фоне, а сохранён был экран входа. Новый номер отбрасывает такой стек.
     */
    private fun resolveBackStackId(startSection: RootSection): Int {
        val savedId = savedStateHandle.get<Int>(KEY_BACK_STACK_ID) ?: 0
        val savedSection = savedStateHandle.get<String>(KEY_SECTION)
        if (savedSection == null || savedSection == startSection.name) return savedId

        return (savedId + 1).also { savedStateHandle[KEY_BACK_STACK_ID] = it }
    }

    private companion object {
        const val KEY_SECTION = "root_section"
        const val KEY_BACK_STACK_ID = "root_back_stack_id"
    }
}
